package br.edu.iff.telerin.geracao;

import br.edu.iff.telerin.ast.Binaria;
import br.edu.iff.telerin.ri.Falha;
import br.edu.iff.telerin.ri.Imediato;
import br.edu.iff.telerin.ri.Instrucao;
import br.edu.iff.telerin.ri.Operacao;
import br.edu.iff.telerin.ri.Valor;
import br.edu.iff.telerin.ri.Variavel;
import br.edu.iff.telerin.semantica.constantes.ValorConstante;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

// O corpo de uma rotina em C++. Cada instrução da representação vira um comando, na mesma ordem, e
// nenhuma expressão C++ tem dois efeitos: a ordem de avaliação de C++ nunca importa.
final class GeradorCorpo {

    private final Nomes nomes;
    private final Escritor saida;
    private final Usos usos;
    // laços em que um vola_minya precisa saltar para a parte 'depois'
    private final Set<Instrucao.Laco> comRotulo = Collections.newSetFromMap(new IdentityHashMap<>());

    private GeradorCorpo(List<Instrucao> corpo, Nomes nomes, Escritor saida) {
        this.nomes = nomes;
        this.saida = saida;
        this.usos = new Usos(corpo);
        Passos.todos(corpo).stream().filter(Instrucao.Laco.class::isInstance).map(Instrucao.Laco.class::cast)
                .filter(laco -> !laco.depois().isEmpty() && Passos.todos(laco.corpo()).stream().anyMatch(
                        passo -> passo instanceof Instrucao.Continua continua && continua.laco() == laco.numero()))
                .forEach(this.comRotulo::add);
    }

    static void gerar(List<Variavel> parametros, List<Instrucao> corpo, Nomes nomes, Escritor saida) {
        GeradorCorpo gerador = new GeradorCorpo(corpo, nomes, saida);
        parametros.forEach(gerador::aceitarSemUso);
        gerador.lista(corpo);
    }

    private void lista(List<Instrucao> passos) {
        passos.forEach(this::instrucao);
    }

    private void instrucao(Instrucao instrucao) {
        switch (instrucao) {
            case Instrucao.Calcula calcula -> this.declarar(calcula.destino(), this.operacao(calcula.operacao()));
            case Instrucao.Declara declara -> this.declarar(declara.variavel(),
                    declara.valor() instanceof Imediato imediato
                            ? TiposCpp.inicializador(imediato) : this.valor(declara.valor()));
            case Instrucao.Atribui atribui -> this.saida.linha("%s = %s;",
                    this.nomes.de(atribui.destino()), this.valor(atribui.valor()));
            case Instrucao.AtribuiElemento atribui -> this.saida.linha("%s.v[%s] = %s;",
                    this.nomes.de(atribui.vetor()), this.valor(atribui.indice()), this.valor(atribui.valor()));
            case Instrucao.Executa executa -> this.saida.linha("%s;", this.operacao(executa.chamada()));
            case Instrucao.Decisao decisao -> this.decisao(decisao);
            case Instrucao.Escopo escopo -> {
                this.saida.abrir("");
                this.lista(escopo.corpo());
                this.saida.fechar();
            }
            case Instrucao.Laco laco -> this.laco(laco);
            case Instrucao.SaiSeNao teste -> this.sairSeNao(teste.condicao());
            // Não se gera switch nem laço dentro de operação: break e continue são sempre do laço certo.
            case Instrucao.Interrompe interrompe -> this.saida.linha("break;");
            case Instrucao.Continua continua -> this.saida.linha(this.temRotulo(continua.laco())
                    ? "goto " + rotulo(continua.laco()) + ";" : "continue;");
            case Instrucao.Retorna retorna -> this.saida.linha("return%s;",
                    retorna.valor().map(valor -> " " + this.valor(valor)).orElse(""));
            case Instrucao.IniciaSerial inicia -> this.saida.linha("tel_iniciar_serial(%dUL);", inicia.taxa());
            case Instrucao.Imprime imprime -> {
                this.saida.linha("%s(%s);", impressao(imprime.valor().tipo()), this.valor(imprime.valor()));
                if (imprime.quebraLinha()) {
                    this.saida.linha("tel_quebra_linha();");
                }
            }
            case Instrucao.EscreveByte escreve ->
                    this.saida.linha("tel_escreve_byte(%s);", this.valor(escreve.valor()));
            case Instrucao.EscreveDigital escreve -> this.saida.linha("digitalWrite(%s, %s);",
                    this.nomes.de(escreve.recurso()), this.valor(escreve.valor()));
            case Instrucao.EscrevePwm escreve -> this.saida.linha("analogWrite(%s, %s);",
                    this.nomes.de(escreve.recurso()), this.valor(escreve.valor()));
            case Instrucao.Espera espera -> this.saida.linha("delay(%s);", this.valor(espera.duracao()));
        }
    }

    private void declarar(Variavel variavel, String valor) {
        boolean constante = variavel.especie() == Variavel.Especie.CONSTANTE
                || (variavel.especie() == Variavel.Especie.TEMPORARIO && !this.usos.atribuida(variavel));
        String nome = this.nomes.de(variavel);
        this.saida.linha("%s%s %s = %s;", constante ? "const " : "", TiposCpp.tipo(variavel.tipo()), nome, valor);
        this.aceitarSemUso(variavel);
    }

    // (void)x diz ao compilador C++ que a variável sem uso é do programa Telerin, não um engano.
    private void aceitarSemUso(Variavel variavel) {
        if (!this.usos.lida(variavel)) {
            this.saida.linha("(void)%s;", this.nomes.de(variavel));
        }
    }

    // vola_delia e vola né: a condição é sempre verdadeira e não há o que testar.
    private void sairSeNao(Valor condicao) {
        if (!(condicao instanceof Imediato imediato)) {
            this.saida.linha("if (!%s) { break; }", this.valor(condicao));
        } else if (!((ValorConstante.Logico) imediato.valor()).valor()) {
            this.saida.linha("break;");
        }
    }

    private void decisao(Instrucao.Decisao decisao) {
        if (decisao.entao().isEmpty() && !decisao.senao().isEmpty()) {
            this.saida.abrir("if (!" + this.valor(decisao.condicao()) + ")");
            this.lista(decisao.senao());
        } else {
            this.saida.abrir("if (" + this.valor(decisao.condicao()) + ")");
            this.lista(decisao.entao());
            if (!decisao.senao().isEmpty()) {
                this.saida.continuar("else");
                this.lista(decisao.senao());
            }
        }
        this.saida.fechar();
    }

    // Todo laço é um for (;;) com o teste no lugar certo. Um continue pularia a parte 'depois'
    // (atualização ou teste final), então vola_minya vira um goto para ela. As chaves do corpo
    // existem porque C++ não deixa um goto passar por cima de uma declaração.
    private void laco(Instrucao.Laco laco) {
        this.saida.abrir("for (;;)");
        this.lista(laco.antes());
        if (this.comRotulo.contains(laco)) {
            this.saida.abrir("");
            this.lista(laco.corpo());
            this.saida.fechar();
            this.saida.rotulo(rotulo(laco.numero()));
        } else {
            this.lista(laco.corpo());
        }
        this.lista(laco.depois());
        this.saida.fechar();
    }

    private boolean temRotulo(int numero) {
        return this.comRotulo.stream().anyMatch(laco -> laco.numero() == numero);
    }

    private static String rotulo(int laco) {
        return "tel_continua" + laco;
    }

    private static String impressao(TipoSemantico tipo) {
        if (tipo instanceof TipoInteiro inteiro) {
            return inteiro.comSinal() ? "tel_imprime_com_sinal" : "tel_imprime_sem_sinal";
        }
        return switch ((Basico) tipo) {
            case REAL -> "tel_imprime_real";
            case LOGICO -> "tel_imprime_logico";
            case NIVEL -> "tel_imprime_nivel";
            case DURACAO -> "tel_imprime_sem_sinal"; // milissegundos
            case TEXTO -> "tel_imprime_texto";
            case INSTANTE, OPCIONAL, VAZIO, NUMERAL, ERRO ->
                    throw new IllegalArgumentException("Tipo que não se imprime: " + tipo);
        };
    }

    // ---- valores e operações ----

    private String valor(Valor valor) {
        return switch (valor) {
            case Imediato imediato -> TiposCpp.literal(imediato);
            case Variavel variavel -> this.nomes.de(variavel);
        };
    }

    private String valores(List<? extends Valor> valores) {
        return valores.stream().map(this::valor).collect(Collectors.joining(", "));
    }

    private String operacao(Operacao operacao) {
        return switch (operacao) {
            case Operacao.Aritmetica aritmetica -> this.aritmetica(aritmetica);
            case Operacao.Comparacao comparacao -> this.comparacao(comparacao);
            case Operacao.Negativo negativo -> negativo.falha()
                    .map(falha -> "tel_nega<" + TiposCpp.tipo(negativo.valor().tipo()) + ">("
                            + this.valor(negativo.valor()) + posicao(falha) + ")")
                    .orElseGet(() -> "-(" + this.valor(negativo.valor()) + ")");
            case Operacao.NaoLogico nao -> "!" + this.valor(nao.valor());
            case Operacao.Conversao conversao -> this.conversao(conversao);
            case Operacao.Bits bits -> this.bits(bits);
            case Operacao.Indice indice -> "tel_indice<" + indice.tamanho() + ", "
                    + TiposCpp.tipo(indice.valor().tipo()) + ">(" + this.valor(indice.valor())
                    + posicao(indice.falha()) + ")";
            case Operacao.Elemento elemento ->
                    this.nomes.de(elemento.vetor()) + ".v[" + this.valor(elemento.indice()) + "]";
            case Operacao.Lista lista -> "{{" + this.valores(lista.elementos()) + "}}";
            case Operacao.Copia copia -> this.valor(copia.valor());
            case Operacao.Contagem contagem -> "tel_contagem<" + TiposCpp.tipo(contagem.valor().tipo()) + ">("
                    + this.valor(contagem.valor()) + posicao(contagem.falha()) + ")";
            case Operacao.Presenca presenca -> this.valor(presenca.opcional()) + ".presente";
            case Operacao.Conteudo conteudo -> this.valor(conteudo.opcional()) + ".valor";
            case Operacao.LeituraDigital leitura -> "uint8_t(digitalRead(" + this.nomes.de(leitura.recurso()) + "))";
            case Operacao.LeituraAnalogica leitura ->
                    "uint16_t(analogRead(" + this.nomes.de(leitura.recurso()) + "))";
            case Operacao.LeituraSerial leitura -> "tel_ler_serial()";
            case Operacao.Relogio relogio -> "uint32_t(millis())";
            case Operacao.Chamada chamada ->
                    this.nomes.de(chamada.funcao()) + "(" + this.valores(chamada.argumentos()) + ")";
        };
    }

    private String aritmetica(Operacao.Aritmetica aritmetica) {
        TipoSemantico tipo = aritmetica.esquerda().tipo();
        String operandos = this.valores(List.of(aritmetica.esquerda(), aritmetica.direita()));
        if (tipo == Basico.INSTANTE) {
            return "tel_diferenca_de_instantes(" + operandos + ")";
        }
        if (aritmetica.falha().isEmpty()) { // só a contagem de voltas, que não passa de zero
            return this.valor(aritmetica.esquerda()) + " " + aritmetica.operador().lexema() + " "
                    + this.valor(aritmetica.direita());
        }
        String nome = switch (aritmetica.operador()) {
            case SOMA -> "tel_soma";
            case SUBTRACAO -> "tel_subtrai";
            case MULTIPLICACAO -> "tel_multiplica";
            case DIVISAO -> "tel_divide";
            case RESTO -> "tel_resto";
            default -> throw new IllegalArgumentException("Não é aritmética: " + aritmetica.operador());
        };
        String variante = tipo == Basico.REAL ? "_real" : tipo == Basico.DURACAO ? "_duracao"
                : "<" + TiposCpp.tipo(tipo) + ">";
        return nome + variante + "(" + operandos + posicao(aritmetica.falha().get()) + ")";
    }

    // x == x é constante, e o g++ reclama: nenhum valor Telerin é NaN.
    private String comparacao(Operacao.Comparacao comparacao) {
        if (comparacao.esquerda() instanceof Variavel && comparacao.esquerda().equals(comparacao.direita())) {
            Binaria.Operador operador = comparacao.operador();
            return String.valueOf(operador == Binaria.Operador.IGUAL || operador == Binaria.Operador.MENOR_IGUAL
                    || operador == Binaria.Operador.MAIOR_IGUAL);
        }
        return this.valor(comparacao.esquerda()) + " " + comparacao.operador().lexema() + " "
                + this.valor(comparacao.direita());
    }

    private String conversao(Operacao.Conversao conversao) {
        String destino = TiposCpp.tipo(conversao.destino());
        String valor = this.valor(conversao.valor());
        if (conversao.falha().isEmpty()) {
            return destino + "(" + valor + ")";
        }
        String posicao = posicao(conversao.falha().get());
        return conversao.valor().tipo() == Basico.REAL
                ? "tel_real_para_inteiro<" + destino + ">(" + valor + posicao + ")"
                : "tel_converte<" + destino + ", " + TiposCpp.tipo(conversao.valor().tipo()) + ">(" + valor + posicao
                        + ")";
    }

    private String bits(Operacao.Bits bits) {
        String tipo = TiposCpp.tipo(bits.tipo());
        String primeiro = this.valor(bits.primeiro());
        return switch (bits.operador()) {
            case E_BIT -> tipo + "(" + primeiro + " & " + this.segundo(bits) + ")";
            case OU_BIT -> tipo + "(" + primeiro + " | " + this.segundo(bits) + ")";
            case XOU_BIT -> tipo + "(" + primeiro + " ^ " + this.segundo(bits) + ")";
            case COMPLEMENTO -> tipo + "(~" + primeiro + ")";
            case DESLOCA_ESQUERDA -> this.desloca("tel_desloca_esquerda", bits);
            case DESLOCA_DIREITA -> this.desloca("tel_desloca_direita", bits);
        };
    }

    private String segundo(Operacao.Bits bits) {
        return this.valor(bits.segundo().orElseThrow());
    }

    private String desloca(String funcao, Operacao.Bits bits) {
        return funcao + "<" + TiposCpp.tipo(bits.tipo()) + ", " + TiposCpp.tipo(bits.segundo().orElseThrow().tipo())
                + ">(" + this.valor(bits.primeiro()) + ", " + this.segundo(bits) + posicao(bits.falha().orElseThrow())
                + ")";
    }

    // Os dois últimos argumentos de toda operação verificada: linha e coluna no .tel.
    private static String posicao(Falha falha) {
        return ", " + falha.posicao().linha() + ", " + falha.posicao().coluna();
    }
}
