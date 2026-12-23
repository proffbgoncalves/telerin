package br.edu.iff.telerin.ri;

import static java.util.stream.Collectors.joining;

import br.edu.iff.telerin.semantica.constantes.ValorConstante;
import java.io.PrintStream;
import java.util.List;
import java.util.Optional;

// A representação em texto: uma instrução por linha, temporários como %1, laços como L1 e, em cada
// operação que pode falhar, os códigos e a posição que a falha informa. docs/representacao.md explica
// cada forma. Switches exaustivos: instrução nova quebra a compilação em vez de sumir da saída.
public final class ImpressoraRi {

    private static final String RECUO = "  ";

    private final PrintStream saida;

    public ImpressoraRi(PrintStream saida) {
        this.saida = saida;
    }

    public void imprimir(ProgramaRi programa) {
        for (ProgramaRi.Recurso recurso : programa.recursos()) {
            this.linha(0, "recurso " + declaracao(recurso.variavel()) + " = " + recurso.pino().palavra()
                    + "(" + recurso.numero() + ")" + recurso.inicial().map(v -> " : " + valor(v)).orElse(""));
        }
        for (ProgramaRi.Global global : programa.globais()) {
            String especie = global.variavel().especie() == Variavel.Especie.CONSTANTE ? "constante " : "global ";
            this.linha(0, especie + declaracao(global.variavel())
                    + global.valor().map(v -> " = " + valor(v)).orElse(""));
        }
        for (ProgramaRi.Funcao funcao : programa.funcoes()) {
            this.linha(0, "função " + funcao.nome() + "("
                    + funcao.parametros().stream().map(ImpressoraRi::declaracao).collect(joining(", "))
                    + "): " + funcao.retorno());
            this.instrucoes(1, funcao.corpo());
        }
        this.linha(0, "minya");
        this.instrucoes(1, programa.minya());
        this.linha(0, "vola");
        this.instrucoes(1, programa.vola());
    }

    private void instrucoes(int nivel, List<Instrucao> instrucoes) {
        instrucoes.forEach(instrucao -> this.instrucao(nivel, instrucao));
    }

    private void instrucao(int nivel, Instrucao instrucao) {
        switch (instrucao) {
            case Instrucao.Calcula i -> this.linha(nivel, declaracao(i.destino()) + " = " + operacao(i.operacao()));
            case Instrucao.Declara i -> this.linha(nivel, declaracao(i.variavel()) + " = " + valor(i.valor()));
            case Instrucao.Atribui i -> this.linha(nivel, valor(i.destino()) + " := " + valor(i.valor()));
            case Instrucao.AtribuiElemento i -> this.linha(nivel, valor(i.vetor()) + "[" + valor(i.indice())
                    + "] := " + valor(i.valor()));
            case Instrucao.Executa i -> this.linha(nivel, operacao(i.chamada()));
            case Instrucao.Decisao i -> {
                this.linha(nivel, "se " + valor(i.condicao()));
                this.instrucoes(nivel + 1, i.entao());
                if (!i.senao().isEmpty()) {
                    this.linha(nivel, "senão");
                    this.instrucoes(nivel + 1, i.senao());
                }
            }
            case Instrucao.Escopo i -> {
                this.linha(nivel, "escopo");
                this.instrucoes(nivel + 1, i.corpo());
            }
            case Instrucao.Laco i -> {
                this.linha(nivel, "laço L" + i.numero());
                this.instrucoes(nivel + 1, i.antes());
                this.linha(nivel, "corpo L" + i.numero());
                this.instrucoes(nivel + 1, i.corpo());
                this.linha(nivel, "continua L" + i.numero());
                this.instrucoes(nivel + 1, i.depois());
                this.linha(nivel, "fim L" + i.numero());
            }
            case Instrucao.SaiSeNao i -> this.linha(nivel, "sai de L" + i.laco() + " se não " + valor(i.condicao()));
            case Instrucao.Interrompe i -> this.linha(nivel, "sai de L" + i.laco());
            case Instrucao.Continua i -> this.linha(nivel, "continua em L" + i.laco());
            case Instrucao.Retorna i -> this.linha(nivel, "retorna" + i.valor().map(v -> " " + valor(v)).orElse(""));
            case Instrucao.IniciaSerial i -> this.linha(nivel, "serial inicia " + i.taxa());
            case Instrucao.Imprime i -> this.linha(nivel, (i.quebraLinha() ? "imprime linha " : "imprime ")
                    + valor(i.valor()) + ": " + i.valor().tipo());
            case Instrucao.EscreveByte i -> this.linha(nivel, "escreve byte " + valor(i.valor()));
            case Instrucao.EscreveDigital i -> this.linha(nivel, "digital " + valor(i.recurso()) + " := "
                    + valor(i.valor()));
            case Instrucao.EscrevePwm i -> this.linha(nivel, "pwm " + valor(i.recurso()) + " := " + valor(i.valor()));
            case Instrucao.Espera i -> this.linha(nivel, "espera " + valor(i.duracao()));
        }
    }

    private static String operacao(Operacao operacao) {
        return switch (operacao) {
            case Operacao.Aritmetica o -> valor(o.esquerda()) + " " + o.operador().lexema() + " "
                    + valor(o.direita()) + falha(o.falha());
            case Operacao.Comparacao o -> valor(o.esquerda()) + " " + o.operador().lexema() + " " + valor(o.direita());
            case Operacao.Negativo o -> "- " + valor(o.valor()) + falha(o.falha());
            case Operacao.NaoLogico o -> "abá " + valor(o.valor());
            case Operacao.Conversao o -> "converte " + valor(o.valor()) + ": " + o.valor().tipo() + falha(o.falha());
            case Operacao.Bits o -> o.operador().palavra() + " " + valor(o.primeiro())
                    + o.segundo().map(segundo -> ", " + valor(segundo)).orElse("") + falha(o.falha());
            case Operacao.Indice o -> "índice " + valor(o.valor()) + " de " + o.tamanho() + falha(Optional.of(o.falha()));
            case Operacao.Elemento o -> valor(o.vetor()) + "[" + valor(o.indice()) + "]";
            case Operacao.Lista o -> "[" + valores(o.elementos()) + "]";
            case Operacao.Copia o -> "copia " + valor(o.valor());
            case Operacao.Contagem o -> "contagem " + valor(o.valor()) + falha(Optional.of(o.falha()));
            case Operacao.Presenca o -> "presença de " + valor(o.opcional());
            case Operacao.Conteudo o -> "conteúdo de " + valor(o.opcional());
            case Operacao.LeituraDigital o -> "lê digital " + valor(o.recurso());
            case Operacao.LeituraAnalogica o -> "lê analógica " + valor(o.recurso());
            case Operacao.LeituraSerial o -> "lê serial";
            case Operacao.Relogio o -> "lê relógio";
            case Operacao.Chamada o -> "chama " + o.funcao() + "(" + valores(o.argumentos()) + ")";
        };
    }

    private static String falha(Optional<Falha> falha) {
        return falha.map(f -> " ou " + f.codigos().stream().map(CodigoErro::toString).collect(joining("/"))
                + " @" + f.posicao().linha() + ":" + f.posicao().coluna()).orElse("");
    }

    private static String declaracao(Variavel variavel) {
        return valor(variavel) + ": " + variavel.tipo();
    }

    private static String valores(List<Valor> valores) {
        return valores.stream().map(ImpressoraRi::valor).collect(joining(", "));
    }

    private static String valor(Valor valor) {
        return switch (valor) {
            case Variavel variavel -> variavel.especie() == Variavel.Especie.TEMPORARIO
                    ? "%" + variavel.nome() : variavel.nome();
            case Imediato imediato -> constante(imediato.valor());
        };
    }

    private static String constante(ValorConstante constante) {
        return switch (constante) {
            case ValorConstante.Inteiro inteiro -> inteiro.valor().toString();
            case ValorConstante.Real real -> Float.toString(real.valor());
            case ValorConstante.Logico logico -> logico.valor() ? "né" : "aba_né";
            case ValorConstante.Nivel nivel -> nivel.alto() ? "duimë" : "dammë";
            case ValorConstante.Duracao duracao -> duracao.milissegundos() + "ms";
            case ValorConstante.Texto texto -> texto.lexema();
            case ValorConstante.Vetor vetor -> vetor.elementos().stream().map(ImpressoraRi::constante)
                    .collect(joining(", ", "[", "]"));
        };
    }

    private void linha(int nivel, String texto) {
        this.saida.print(RECUO.repeat(nivel));
        this.saida.println(texto);
    }
}
