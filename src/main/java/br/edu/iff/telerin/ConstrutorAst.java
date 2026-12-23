package br.edu.iff.telerin;

import br.edu.iff.telerin.TelerinParser.*;
import br.edu.iff.telerin.ast.*;
import br.edu.iff.telerin.ast.Binaria.Operador;
import br.edu.iff.telerin.ast.TipoSimples.Base;
import java.util.List;
import java.util.Optional;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.RuleNode;
import org.antlr.v4.runtime.tree.TerminalNode;

// Transforma a árvore do parser na AST (o mapa regra -> nó está em docs/ast_nos.md).
// Só aceita árvore sem erro sintático. Os lexemas passam como vieram: quem interpreta é a semântica.
public final class ConstrutorAst extends TelerinParserBaseVisitor<No> {

    public static Programa construir(ProgramaContext arvore) {
        return new ConstrutorAst().visitPrograma(arvore);
    }

    // Regra sem visitX próprio chegaria aqui e devolveria null em silêncio; melhor falhar alto.
    @Override
    public No visitChildren(RuleNode no) {
        throw naoTratado((ParserRuleContext) no.getRuleContext());
    }

    // ---- programa e declarações ----

    @Override
    public Programa visitPrograma(ProgramaContext ctx) {
        return new Programa(posicao(ctx),
                ctx.blocoHauda().declaracaoRecurso().stream().map(this::visitDeclaracaoRecurso).toList(),
                ctx.declaracaoGlobal().stream().map(this::visitDeclaracaoGlobal).toList(),
                ctx.funcao().stream().map(this::visitFuncao).toList(),
                this.visitBloco(ctx.blocoMinya().bloco()),
                this.visitBloco(ctx.blocoVola().bloco()));
    }

    @Override
    public Recurso visitDeclaracaoRecurso(DeclaracaoRecursoContext ctx) {
        TipoSimples tipo = new TipoSimples(posicao(ctx), baseDoRecurso(ctx.tipoRecurso()));
        return new Recurso(posicao(ctx), tipo, identificador(ctx.ID()), this.visitPino(ctx.pino()),
                this.opcional(ctx.expressao()));
    }

    @Override
    public Pino visitPino(PinoContext ctx) {
        Pino.Tipo tipo = ctx.DIGITAL_PIN() != null ? Pino.Tipo.DIGITAL : Pino.Tipo.ANALOGICO;
        return new Pino(posicao(ctx), tipo, inteiro(ctx.INT_LITERAL()));
    }

    @Override
    public Declaracao visitDeclaracaoGlobal(DeclaracaoGlobalContext ctx) {
        if (ctx.declaracaoConstante() != null) {
            return this.visitDeclaracaoConstante(ctx.declaracaoConstante());
        }
        return new Variavel(posicao(ctx), this.visitTipo(ctx.tipo()), identificador(ctx.ID()),
                this.opcional(ctx.expressao()));
    }

    @Override
    public Declaracao visitDeclaracaoLocal(DeclaracaoLocalContext ctx) {
        if (ctx.declaracaoConstante() != null) {
            return this.visitDeclaracaoConstante(ctx.declaracaoConstante());
        }
        return new Variavel(posicao(ctx), this.visitTipo(ctx.tipo()), identificador(ctx.ID()),
                Optional.of(this.visitExpressao(ctx.expressao())));
    }

    @Override
    public Constante visitDeclaracaoConstante(DeclaracaoConstanteContext ctx) {
        return new Constante(posicao(ctx), this.visitTipo(ctx.tipo()), identificador(ctx.ID()),
                this.visitExpressao(ctx.expressao()));
    }

    @Override
    public Funcao visitFuncao(FuncaoContext ctx) {
        List<Parametro> parametros = ctx.listaParametros() == null
                ? List.of()
                : ctx.listaParametros().parametro().stream().map(this::visitParametro).toList();
        return new Funcao(posicao(ctx), this.visitTipo(ctx.tipo()), identificador(ctx.ID()), parametros,
                this.visitBloco(ctx.bloco()));
    }

    @Override
    public Parametro visitParametro(ParametroContext ctx) {
        return new Parametro(posicao(ctx), this.visitTipo(ctx.tipo()), identificador(ctx.ID()));
    }

    // ---- tipos ----

    @Override
    public TipoEscrito visitTipo(TipoContext ctx) {
        return ctx.tipoVetor() != null
                ? this.visitTipoVetor(ctx.tipoVetor())
                : this.visitTipoSimples(ctx.tipoSimples());
    }

    @Override
    public TipoVetor visitTipoVetor(TipoVetorContext ctx) {
        return new TipoVetor(posicao(ctx), this.visitTipoSimples(ctx.tipoSimples()), inteiro(ctx.INT_LITERAL()));
    }

    @Override
    public TipoSimples visitTipoSimples(TipoSimplesContext ctx) {
        if (ctx.tipoNumerico() != null) {
            return this.visitTipoNumerico(ctx.tipoNumerico());
        }
        if (ctx.tipoRecurso() != null) {
            return new TipoSimples(posicao(ctx), baseDoRecurso(ctx.tipoRecurso()));
        }
        Base base = switch (ctx.getStart().getType()) {
            case TelerinParser.BOOL_TYPE -> Base.LOGICO;
            case TelerinParser.LEVEL_TYPE -> Base.NIVEL;
            case TelerinParser.TIME_TYPE -> ctx.MILLIS() != null ? Base.INSTANTE : Base.DURACAO;
            case TelerinParser.TEXT_TYPE -> Base.TEXTO;
            case TelerinParser.OPTIONAL_BYTE_TYPE -> Base.OPCIONAL;
            case TelerinParser.VOID -> Base.VAZIO;
            default -> throw naoTratado(ctx);
        };
        return new TipoSimples(posicao(ctx), base);
    }

    @Override
    public TipoSimples visitTipoNumerico(TipoNumericoContext ctx) {
        Base base = switch (ctx.getStart().getType()) {
            case TelerinParser.INT_TYPE -> Base.INTEIRO;
            case TelerinParser.BYTE_TYPE -> Base.BYTE;
            case TelerinParser.FLOAT -> Base.REAL;
            default -> throw naoTratado(ctx);
        };
        return new TipoSimples(posicao(ctx), base,
                Optional.ofNullable(ctx.largura()).map(largura -> inteiro(largura.INT_LITERAL())));
    }

    private static Base baseDoRecurso(TipoRecursoContext ctx) {
        return switch (ctx.getStart().getType()) {
            case TelerinParser.OUTPUT -> Base.SAIDA_DIGITAL;
            case TelerinParser.INPUT -> Base.ENTRADA_DIGITAL;
            case TelerinParser.INPUT_PULLUP -> Base.ENTRADA_PULLUP;
            case TelerinParser.ANALOG_INPUT -> Base.ENTRADA_ANALOGICA;
            case TelerinParser.PWM_OUTPUT -> Base.SAIDA_PWM;
            default -> throw naoTratado(ctx);
        };
    }

    // ---- blocos e comandos ----

    @Override
    public Bloco visitBloco(BlocoContext ctx) {
        return new Bloco(posicao(ctx), ctx.itemBloco().stream().map(this::visitItemBloco).toList());
    }

    @Override
    public ItemBloco visitItemBloco(ItemBlocoContext ctx) {
        return ctx.declaracaoLocal() != null
                ? this.visitDeclaracaoLocal(ctx.declaracaoLocal())
                : this.visitComando(ctx.comando());
    }

    // Toda alternativa de 'comando' começa pela regra que interessa; o ';' é descartado.
    @Override
    public Comando visitComando(ComandoContext ctx) {
        return (Comando) this.visit(ctx.getChild(0));
    }

    @Override
    public Atribuicao visitAtribuicao(AtribuicaoContext ctx) {
        return new Atribuicao(posicao(ctx), this.visitAlvo(ctx.alvo()), this.visitExpressao(ctx.expressao()));
    }

    @Override
    public Alvo visitAlvo(AlvoContext ctx) {
        if (ctx.expressao() == null) {
            return nome(ctx.ID());
        }
        return new AcessoVetor(posicao(ctx), nome(ctx.ID()), this.visitExpressao(ctx.expressao()));
    }

    // O segundo token diz qual é a ação; o primeiro é sempre 'ela'.
    @Override
    public Acao visitAcao(AcaoContext ctx) {
        if (ctx.chamada() != null) {
            return this.comandoChamada(ctx, ctx.chamada());
        }
        Expressao valor = this.visitExpressao(ctx.expressao());
        TerminalNode operacao = (TerminalNode) ctx.getChild(1);
        return switch (operacao.getSymbol().getType()) {
            case TelerinParser.SERIAL_PRINT -> new Impressao(posicao(ctx), Impressao.Modo.IMPRIME, valor);
            case TelerinParser.SERIAL_PRINTLN -> new Impressao(posicao(ctx), Impressao.Modo.IMPRIME_LINHA, valor);
            case TelerinParser.SERIAL_WRITE -> new Impressao(posicao(ctx), Impressao.Modo.ESCREVE_BYTE, valor);
            case TelerinParser.DELAY -> new Espera(posicao(ctx), valor);
            case TelerinParser.DIGITAL_WRITE ->
                    new EscritaRecurso(posicao(ctx), EscritaRecurso.Modo.DIGITAL, valor, nome(ctx.ID()));
            case TelerinParser.ANALOG_WRITE ->
                    new EscritaRecurso(posicao(ctx), EscritaRecurso.Modo.PWM, valor, nome(ctx.ID()));
            default -> throw naoTratado(ctx);
        };
    }

    private ComandoChamada comandoChamada(ParserRuleContext ctx, ChamadaContext chamada) {
        return new ComandoChamada(posicao(ctx), this.visitChamada(chamada));
    }

    @Override
    public InicioSerial visitInicioSerial(InicioSerialContext ctx) {
        return new InicioSerial(posicao(ctx), inteiro(ctx.INT_LITERAL()));
    }

    @Override
    public Condicional visitCondicional(CondicionalContext ctx) {
        return new Condicional(posicao(ctx), this.visitExpressao(ctx.expressao()),
                Optional.ofNullable(ctx.ID()).map(ConstrutorAst::identificador),
                this.visitBloco(ctx.bloco(0)),
                Optional.ofNullable(ctx.bloco(1)).map(this::visitBloco));
    }

    @Override
    public Selecao visitSelecao(SelecaoContext ctx) {
        return new Selecao(posicao(ctx), this.visitExpressao(ctx.expressao()),
                ctx.caso().stream().map(this::visitCaso).toList(),
                Optional.ofNullable(ctx.casoPadrao()).map(padrao -> this.visitBloco(padrao.bloco())));
    }

    @Override
    public Caso visitCaso(CasoContext ctx) {
        return new Caso(posicao(ctx), this.visitExpressao(ctx.expressao()), this.visitBloco(ctx.bloco()));
    }

    @Override
    public Enquanto visitLacoEnquanto(LacoEnquantoContext ctx) {
        return new Enquanto(posicao(ctx), this.visitExpressao(ctx.expressao()), this.visitBloco(ctx.bloco()));
    }

    @Override
    public Para visitLacoPara(LacoParaContext ctx) {
        return new Para(posicao(ctx),
                Optional.ofNullable(ctx.inicioPara()).map(this::visitInicioPara),
                this.opcional(ctx.expressao()),
                Optional.ofNullable(ctx.atualizacaoPara()).map(this::visitAtualizacaoPara),
                this.visitBloco(ctx.bloco()));
    }

    @Override
    public InicioPara visitInicioPara(InicioParaContext ctx) {
        if (ctx.atribuicao() != null) {
            return this.visitAtribuicao(ctx.atribuicao());
        }
        if (ctx.chamada() != null) {
            return this.comandoChamada(ctx, ctx.chamada());
        }
        return new Variavel(posicao(ctx), this.visitTipo(ctx.tipo()), identificador(ctx.ID()),
                Optional.of(this.visitExpressao(ctx.expressao())));
    }

    @Override
    public ComandoSimples visitAtualizacaoPara(AtualizacaoParaContext ctx) {
        return ctx.atribuicao() != null
                ? this.visitAtribuicao(ctx.atribuicao())
                : this.comandoChamada(ctx, ctx.chamada());
    }

    @Override
    public Faca visitLacoFaca(LacoFacaContext ctx) {
        return new Faca(posicao(ctx), this.visitBloco(ctx.bloco()), this.visitExpressao(ctx.expressao()));
    }

    @Override
    public Contado visitLacoContado(LacoContadoContext ctx) {
        return new Contado(posicao(ctx), this.visitExpressao(ctx.expressao()), this.visitBloco(ctx.bloco()));
    }

    @Override
    public Interrupcao visitComandoInterrupcao(ComandoInterrupcaoContext ctx) {
        return new Interrupcao(posicao(ctx));
    }

    @Override
    public Continuacao visitComandoContinuacao(ComandoContinuacaoContext ctx) {
        return new Continuacao(posicao(ctx));
    }

    @Override
    public Retorno visitComandoRetorno(ComandoRetornoContext ctx) {
        return new Retorno(posicao(ctx), this.opcional(ctx.expressao()));
    }

    // ---- expressões ----

    @Override
    public Expressao visitExpressao(ExpressaoContext ctx) {
        return this.visitExpressaoOu(ctx.expressaoOu());
    }

    @Override
    public Expressao visitExpressaoOu(ExpressaoOuContext ctx) {
        return this.cadeia(ctx);
    }

    @Override
    public Expressao visitExpressaoE(ExpressaoEContext ctx) {
        return this.cadeia(ctx);
    }

    @Override
    public Expressao visitExpressaoRelacional(ExpressaoRelacionalContext ctx) {
        return this.cadeia(ctx);
    }

    @Override
    public Expressao visitExpressaoAditiva(ExpressaoAditivaContext ctx) {
        return this.cadeia(ctx);
    }

    @Override
    public Expressao visitExpressaoMultiplicativa(ExpressaoMultiplicativaContext ctx) {
        return this.cadeia(ctx);
    }

    // operando (operador operando)*, montado à esquerda: a - b - c = (a - b) - c.
    // Operando sozinho não gera nó: é assim que os níveis de precedência somem da árvore.
    private Expressao cadeia(ParserRuleContext ctx) {
        Expressao resultado = this.expressao(ctx.getChild(0));
        for (int i = 1; i + 1 < ctx.getChildCount(); i += 2) {
            Token operador = tokenDoOperador(ctx.getChild(i));
            resultado = new Binaria(posicao(ctx), operadorBinario(operador), posicao(operador), resultado,
                    this.expressao(ctx.getChild(i + 1)));
        }
        return resultado;
    }

    // Os operadores relacionais têm uma regra só deles; os demais são tokens soltos.
    private static Token tokenDoOperador(ParseTree no) {
        return no instanceof OperadorRelacionalContext relacional
                ? relacional.getStart()
                : ((TerminalNode) no).getSymbol();
    }

    private static Operador operadorBinario(Token token) {
        return switch (token.getType()) {
            case TelerinParser.PLUS -> Operador.SOMA;
            case TelerinParser.MINUS -> Operador.SUBTRACAO;
            case TelerinParser.STAR -> Operador.MULTIPLICACAO;
            case TelerinParser.SLASH -> Operador.DIVISAO;
            case TelerinParser.PERCENT -> Operador.RESTO;
            case TelerinParser.LT -> Operador.MENOR;
            case TelerinParser.LE -> Operador.MENOR_IGUAL;
            case TelerinParser.GT -> Operador.MAIOR;
            case TelerinParser.GE -> Operador.MAIOR_IGUAL;
            case TelerinParser.EQ -> Operador.IGUAL;
            case TelerinParser.NE -> Operador.DIFERENTE;
            case TelerinParser.AND -> Operador.E;
            case TelerinParser.OR -> Operador.OU;
            default -> throw new IllegalStateException("Operador binário não tratado: " + token.getText());
        };
    }

    @Override
    public Expressao visitExpressaoUnaria(ExpressaoUnariaContext ctx) {
        if (ctx.expressaoPrimaria() != null) {
            return this.visitExpressaoPrimaria(ctx.expressaoPrimaria());
        }
        Unaria.Operador operador = ctx.NOT() != null ? Unaria.Operador.NEGACAO_LOGICA : Unaria.Operador.MENOS;
        return new Unaria(posicao(ctx), operador, this.visitExpressaoUnaria(ctx.expressaoUnaria()));
    }

    @Override
    public Expressao visitExpressaoPrimaria(ExpressaoPrimariaContext ctx) {
        if (ctx.ID() != null) {
            return nome(ctx.ID());
        }
        if (ctx.expressao() != null) {
            return this.visitExpressao(ctx.expressao()); // parênteses não geram nó
        }
        return this.expressao(ctx.getChild(0));
    }

    @Override
    public Literal visitLiteral(LiteralContext ctx) {
        Literal.Categoria categoria = switch (ctx.getStart().getType()) {
            case TelerinParser.INT_LITERAL -> Literal.Categoria.INTEIRO;
            case TelerinParser.FLOAT_LITERAL -> Literal.Categoria.REAL;
            case TelerinParser.STRING_LITERAL -> Literal.Categoria.TEXTO;
            case TelerinParser.TRUE -> Literal.Categoria.VERDADEIRO;
            case TelerinParser.FALSE -> Literal.Categoria.FALSO;
            case TelerinParser.HIGH -> Literal.Categoria.ALTO;
            case TelerinParser.LOW -> Literal.Categoria.BAIXO;
            default -> throw naoTratado(ctx);
        };
        return new Literal(posicao(ctx), categoria, ctx.getText());
    }

    @Override
    public AcessoVetor visitAcessoVetor(AcessoVetorContext ctx) {
        return new AcessoVetor(posicao(ctx), nome(ctx.ID()), this.visitExpressao(ctx.expressao()));
    }

    @Override
    public Chamada visitChamada(ChamadaContext ctx) {
        return new Chamada(posicao(ctx), nome(ctx.ID()), this.argumentos(ctx.listaArgumentos()));
    }

    @Override
    public ListaVetor visitListaVetor(ListaVetorContext ctx) {
        return new ListaVetor(posicao(ctx), this.argumentos(ctx.listaArgumentos()));
    }

    private List<Expressao> argumentos(ListaArgumentosContext ctx) {
        return ctx == null ? List.of() : ctx.expressao().stream().map(this::visitExpressao).toList();
    }

    @Override
    public Conversao visitConversao(ConversaoContext ctx) {
        return new Conversao(posicao(ctx), this.visitTipoNumerico(ctx.tipoNumerico()),
                this.visitExpressao(ctx.expressao()));
    }

    @Override
    public OperacaoBits visitOperacaoBits(OperacaoBitsContext ctx) {
        OperacaoBits.Operador operador = switch (ctx.getStart().getType()) {
            case TelerinParser.BIT_AND -> OperacaoBits.Operador.E_BIT;
            case TelerinParser.BIT_OR -> OperacaoBits.Operador.OU_BIT;
            case TelerinParser.BIT_XOR -> OperacaoBits.Operador.XOU_BIT;
            case TelerinParser.BIT_NOT -> OperacaoBits.Operador.COMPLEMENTO;
            case TelerinParser.SHIFT_LEFT -> OperacaoBits.Operador.DESLOCA_ESQUERDA;
            case TelerinParser.SHIFT_RIGHT -> OperacaoBits.Operador.DESLOCA_DIREITA;
            default -> throw naoTratado(ctx);
        };
        return new OperacaoBits(posicao(ctx), operador, inteiro(ctx.largura().INT_LITERAL()),
                this.visitExpressao(ctx.expressao(0)), this.opcional(ctx.expressao(1)));
    }

    @Override
    public Duracao visitDuracao(DuracaoContext ctx) {
        return new Duracao(posicao(ctx), inteiro(ctx.INT_LITERAL(0)), inteiro(ctx.INT_LITERAL(1)));
    }

    @Override
    public Leitura visitLeitura(LeituraContext ctx) {
        Leitura.Tipo tipo = switch (ctx.getStart().getType()) {
            case TelerinParser.DIGITAL_READ -> Leitura.Tipo.DIGITAL;
            case TelerinParser.ANALOG_READ -> Leitura.Tipo.ANALOGICA;
            case TelerinParser.SERIAL_READ -> Leitura.Tipo.SERIAL;
            case TelerinParser.MILLIS -> Leitura.Tipo.RELOGIO;
            default -> throw naoTratado(ctx);
        };
        return new Leitura(posicao(ctx), tipo, Optional.ofNullable(ctx.ID()).map(ConstrutorAst::nome));
    }

    // ---- apoio ----

    private Expressao expressao(ParseTree no) {
        return (Expressao) this.visit(no);
    }

    private Optional<Expressao> opcional(ExpressaoContext ctx) {
        return Optional.ofNullable(ctx).map(this::visitExpressao);
    }

    private static Identificador identificador(TerminalNode id) {
        return new Identificador(posicao(id.getSymbol()), id.getText());
    }

    private static Nome nome(TerminalNode id) {
        return new Nome(posicao(id.getSymbol()), id.getText());
    }

    private static Inteiro inteiro(TerminalNode numeral) {
        return new Inteiro(posicao(numeral.getSymbol()), numeral.getText());
    }

    private static Posicao posicao(ParserRuleContext ctx) {
        return posicao(ctx.getStart());
    }

    // O ANTLR conta a coluna a partir de 0; a AST, a partir de 1.
    private static Posicao posicao(Token token) {
        return new Posicao(token.getLine(), token.getCharPositionInLine() + 1);
    }

    private static IllegalStateException naoTratado(ParserRuleContext ctx) {
        return new IllegalStateException("Regra sem tradução para a AST: "
                + TelerinParser.ruleNames[ctx.getRuleIndex()] + " em " + posicao(ctx) + ": " + ctx.getText());
    }
}
