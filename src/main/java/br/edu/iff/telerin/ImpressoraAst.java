package br.edu.iff.telerin;

import br.edu.iff.telerin.ast.*;
import java.io.PrintStream;
import java.util.Optional;

// AST indentada: um nó por linha, com a posição no fim (@linha:coluna). Onde um nó tem filhos
// opcionais ou de mesmo tipo com papéis diferentes, o papel vem antes ("senao: Bloco @3:7").
// Os switches são exaustivos, sem default: nó novo quebra a compilação em vez de sumir da saída.
public final class ImpressoraAst {

    private static final String RECUO = "  ";

    private final PrintStream saida;

    public ImpressoraAst(PrintStream saida) {
        this.saida = saida;
    }

    public void imprimir(Programa programa) {
        this.linha(0, "", "Programa", programa);
        programa.recursos().forEach(recurso -> this.recurso(1, recurso));
        programa.globais().forEach(global -> this.item(1, "", global));
        programa.funcoes().forEach(funcao -> this.funcao(1, funcao));
        this.bloco(1, "minya: ", programa.minya());
        this.bloco(1, "vola: ", programa.vola());
    }

    // ---- declarações ----

    private void recurso(int nivel, Recurso recurso) {
        Pino pino = recurso.pino();
        this.linha(nivel, "", "Recurso " + recurso.nome().texto() + ": " + tipo(recurso.tipo()) + " = "
                + pino.tipo().palavra() + "(" + pino.numero().lexema() + ")", recurso);
        this.opcional(nivel + 1, "", recurso.valorInicial());
    }

    private void funcao(int nivel, Funcao funcao) {
        this.linha(nivel, "", "Funcao " + funcao.nome().texto() + ": " + tipo(funcao.retorno()), funcao);
        for (Parametro parametro : funcao.parametros()) {
            this.linha(nivel + 1, "", "Parametro " + parametro.nome().texto() + ": " + tipo(parametro.tipo()),
                    parametro);
        }
        this.bloco(nivel + 1, "", funcao.corpo());
    }

    // ---- blocos e comandos ----

    private void bloco(int nivel, String papel, Bloco bloco) {
        this.linha(nivel, papel, "Bloco", bloco);
        bloco.itens().forEach(item -> this.item(nivel + 1, "", item));
    }

    private void item(int nivel, String papel, ItemBloco item) {
        int filho = nivel + 1;
        switch (item) {
            case Variavel variavel -> {
                this.linha(nivel, papel, "Variavel " + variavel.nome().texto() + ": " + tipo(variavel.tipo()), item);
                this.opcional(filho, "", variavel.inicializador());
            }
            case Constante constante -> {
                this.linha(nivel, papel, "Constante " + constante.nome().texto() + ": " + tipo(constante.tipo()), item);
                this.expressao(filho, "", constante.valor());
            }
            case Atribuicao atribuicao -> {
                this.linha(nivel, papel, "Atribuicao", item);
                this.expressao(filho, "", atribuicao.alvo());
                this.expressao(filho, "", atribuicao.valor());
            }
            case ComandoChamada comando -> {
                this.linha(nivel, papel, "ComandoChamada", item);
                this.expressao(filho, "", comando.chamada());
            }
            case Impressao impressao -> {
                this.linha(nivel, papel, "Impressao " + impressao.modo(), item);
                this.expressao(filho, "", impressao.valor());
            }
            case Espera espera -> {
                this.linha(nivel, papel, "Espera", item);
                this.expressao(filho, "", espera.duracao());
            }
            case EscritaRecurso escrita -> {
                this.linha(nivel, papel, "EscritaRecurso " + escrita.modo(), item);
                this.expressao(filho, "valor: ", escrita.valor());
                this.expressao(filho, "recurso: ", escrita.recurso());
            }
            case InicioSerial inicio -> this.linha(nivel, papel, "InicioSerial " + inicio.taxa().lexema(), item);
            case Condicional condicional -> this.condicional(nivel, papel, condicional);
            case Selecao selecao -> this.selecao(nivel, papel, selecao);
            case Enquanto enquanto -> {
                this.linha(nivel, papel, "Enquanto", item);
                this.expressao(filho, "condicao: ", enquanto.condicao());
                this.bloco(filho, "corpo: ", enquanto.corpo());
            }
            case Para para -> this.para(nivel, papel, para);
            case Faca faca -> {
                this.linha(nivel, papel, "Faca", item);
                this.bloco(filho, "corpo: ", faca.corpo());
                this.expressao(filho, "condicao: ", faca.condicao());
            }
            case Contado contado -> {
                this.linha(nivel, papel, "Contado", item);
                this.expressao(filho, "contagem: ", contado.contagem());
                this.bloco(filho, "corpo: ", contado.corpo());
            }
            case Interrupcao interrupcao -> this.linha(nivel, papel, "Interrupcao", item);
            case Continuacao continuacao -> this.linha(nivel, papel, "Continuacao", item);
            case Retorno retorno -> {
                this.linha(nivel, papel, "Retorno", item);
                this.opcional(filho, "", retorno.valor());
            }
        }
    }

    private void condicional(int nivel, String papel, Condicional condicional) {
        this.linha(nivel, papel, "Condicional", condicional);
        this.expressao(nivel + 1, "condicao: ", condicional.condicao());
        condicional.vinculo().ifPresent(nome ->
                this.linha(nivel + 1, "vinculo: ", "Identificador " + nome.texto(), nome));
        this.bloco(nivel + 1, "entao: ", condicional.entao());
        condicional.senao().ifPresent(bloco -> this.bloco(nivel + 1, "senao: ", bloco));
    }

    private void selecao(int nivel, String papel, Selecao selecao) {
        this.linha(nivel, papel, "Selecao", selecao);
        this.expressao(nivel + 1, "seletor: ", selecao.seletor());
        for (Caso caso : selecao.casos()) {
            this.linha(nivel + 1, "", "Caso", caso);
            this.expressao(nivel + 2, "", caso.valor());
            this.bloco(nivel + 2, "", caso.corpo());
        }
        selecao.padrao().ifPresent(bloco -> this.bloco(nivel + 1, "padrao: ", bloco));
    }

    private void para(int nivel, String papel, Para para) {
        this.linha(nivel, papel, "Para", para);
        para.inicio().ifPresent(inicio -> {
            switch (inicio) {
                case Variavel variavel -> this.item(nivel + 1, "inicio: ", variavel);
                case ComandoSimples comando -> this.item(nivel + 1, "inicio: ", comando);
            }
        });
        this.opcional(nivel + 1, "condicao: ", para.condicao());
        para.atualizacao().ifPresent(comando -> this.item(nivel + 1, "atualizacao: ", comando));
        this.bloco(nivel + 1, "corpo: ", para.corpo());
    }

    // ---- expressões ----

    private void opcional(int nivel, String papel, Optional<Expressao> expressao) {
        expressao.ifPresent(valor -> this.expressao(nivel, papel, valor));
    }

    private void expressao(int nivel, String papel, Expressao expressao) {
        int filho = nivel + 1;
        switch (expressao) {
            case Nome nome -> this.linha(nivel, papel, "Nome " + nome.texto(), nome);
            case Literal literal ->
                    this.linha(nivel, papel, "Literal " + literal.categoria() + " " + literal.lexema(), literal);
            case AcessoVetor acesso -> {
                this.linha(nivel, papel, "AcessoVetor", acesso);
                this.expressao(filho, "", acesso.vetor());
                this.expressao(filho, "", acesso.indice());
            }
            case Unaria unaria -> {
                this.linha(nivel, papel, "Unaria " + unaria.operador(), unaria);
                this.expressao(filho, "", unaria.operando());
            }
            case Binaria binaria -> {
                this.linha(nivel, papel, "Binaria " + binaria.operador(), binaria,
                        " operador @" + binaria.posicaoOperador());
                this.expressao(filho, "", binaria.esquerda());
                this.expressao(filho, "", binaria.direita());
            }
            case Chamada chamada -> {
                this.linha(nivel, papel, "Chamada " + chamada.funcao().texto(), chamada);
                chamada.argumentos().forEach(argumento -> this.expressao(filho, "", argumento));
            }
            case Conversao conversao -> {
                this.linha(nivel, papel, "Conversao " + tipo(conversao.destino()), conversao);
                this.expressao(filho, "", conversao.operando());
            }
            case OperacaoBits bits -> {
                this.linha(nivel, papel, "OperacaoBits " + bits.operador() + "<" + bits.largura().lexema() + ">", bits);
                this.expressao(filho, "", bits.primeiro());
                this.opcional(filho, "", bits.segundo());
            }
            case Duracao duracao -> this.linha(nivel, papel, "Duracao " + duracao.numerador().lexema() + "/"
                    + duracao.denominador().lexema(), duracao);
            case Leitura leitura -> {
                this.linha(nivel, papel, "Leitura " + leitura.tipo(), leitura);
                leitura.recurso().ifPresent(recurso -> this.expressao(filho, "", recurso));
            }
            case ListaVetor lista -> {
                this.linha(nivel, papel, "ListaVetor", lista);
                lista.elementos().forEach(elemento -> this.expressao(filho, "", elemento));
            }
        }
    }

    // ---- apoio ----

    // O tipo como foi escrito: canat<16>, [duinë; 2].
    private static String tipo(TipoEscrito tipo) {
        return switch (tipo) {
            case TipoSimples simples -> simples.base().palavra()
                    + simples.largura().map(largura -> "<" + largura.lexema() + ">").orElse("");
            case TipoVetor vetor -> "[" + tipo(vetor.elemento()) + "; " + vetor.tamanho().lexema() + "]";
        };
    }

    private void linha(int nivel, String papel, String texto, No no) {
        this.linha(nivel, papel, texto, no, "");
    }

    private void linha(int nivel, String papel, String texto, No no, String complemento) {
        this.saida.println(RECUO.repeat(nivel) + papel + texto + " @" + no.posicao() + complemento);
    }
}
