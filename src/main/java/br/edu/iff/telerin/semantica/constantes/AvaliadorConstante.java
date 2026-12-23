package br.edu.iff.telerin.semantica.constantes;

import br.edu.iff.telerin.ast.Binaria;
import br.edu.iff.telerin.ast.OperacaoBits;
import br.edu.iff.telerin.ast.Unaria;
import br.edu.iff.telerin.semantica.constantes.ValorConstante.Duracao;
import br.edu.iff.telerin.semantica.constantes.ValorConstante.Inteiro;
import br.edu.iff.telerin.semantica.constantes.ValorConstante.Logico;
import br.edu.iff.telerin.semantica.constantes.ValorConstante.Nivel;
import br.edu.iff.telerin.semantica.constantes.ValorConstante.Real;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Optional;

/**
 * Aritmética constante do Telerin, sem depender de {@code int} nem {@code double} de Java como
 * semântica da linguagem (seção 22.7): inteiros em {@link BigInteger} com a largura e o sinal
 * do tipo, duinë em binary32, durações em milissegundos de 0 a 4294967295.
 *
 * <p>Classe pura e sem estado: cada método recebe valores e devolve uma {@link Avaliacao}, um
 * valor ou a mensagem do erro (sem posição; quem chama sabe onde está o nó). Os tipos dos
 * operandos já foram conferidos pela passada de tipos; operandos que não combinam são bug do
 * chamador e lançam {@link IllegalArgumentException}.
 *
 * <p>Pergunta "esta expressão é constante? qual o valor?": veja {@link ValoresConstantes}.
 */
public final class AvaliadorConstante {

    /** Maior duração: uint32_t em milissegundos. */
    public static final long DURACAO_MAXIMA = 4_294_967_295L;

    private static final BigInteger MILISSEGUNDOS_POR_SEGUNDO = BigInteger.valueOf(1000);
    private static final BigInteger DURACAO_MAXIMA_BIG = BigInteger.valueOf(DURACAO_MAXIMA);

    private AvaliadorConstante() {
    }

    // ---- literais ----

    /** Literal inteiro adotando o tipo do contexto: "Valor fora da faixa de canat_min: 256". */
    public static Avaliacao literalInteiro(BigInteger valor, TipoInteiro tipo) {
        return AritmeticaInteira.ajustar(valor, tipo);
    }

    /**
     * Literal com negação imediata: o menor valor com sinal só existe assim. {@code -128} cabe
     * em canat&lt;8&gt; embora 128 sozinho não caiba (seção 22.3).
     */
    public static Avaliacao negacaoDeLiteral(BigInteger literal, TipoInteiro tipo) {
        return AritmeticaInteira.ajustar(literal.negate(), tipo);
    }

    /** Literal duinë arredondado para binary32; os que passam do maior finito são F-RANGE. */
    public static Avaliacao literalReal(String lexema) {
        float valor = Float.parseFloat(lexema);
        if (!Float.isFinite(valor)) {
            return Avaliacao.falha("Valor fora da faixa de duinë: " + NumeroEmMensagem.de(lexema));
        }
        return Avaliacao.ok(new Real(valor));
    }

    /**
     * {@code lúmë(n, d)} vale 1000 * n / d milissegundos: o quociente tem de ser inteiro e caber
     * em uint32_t (seção 22.4). O produto intermediário é BigInteger, não transborda.
     */
    public static Avaliacao duracao(BigInteger numerador, BigInteger denominador) {
        Avaliacao invalida = Avaliacao.falha("Duração inválida: lúmë(" + NumeroEmMensagem.de(numerador) + ", "
                + NumeroEmMensagem.de(denominador) + ")");
        if (numerador.signum() < 0 || denominador.signum() <= 0) {
            return invalida;
        }
        BigInteger[] divisao = numerador.multiply(MILISSEGUNDOS_POR_SEGUNDO).divideAndRemainder(denominador);
        if (divisao[1].signum() != 0 || divisao[0].compareTo(DURACAO_MAXIMA_BIG) > 0) {
            return invalida;
        }
        return Avaliacao.ok(new Duracao(divisao[0].longValueExact()));
    }

    // ---- operadores ----

    public static Avaliacao unaria(Unaria.Operador operador, ValorConstante operando) {
        if (operador == Unaria.Operador.NEGACAO_LOGICA && operando instanceof Logico logico) {
            return Avaliacao.ok(new Logico(!logico.valor()));
        }
        if (operador == Unaria.Operador.MENOS && operando instanceof Inteiro inteiro) {
            return AritmeticaInteira.negar(inteiro);
        }
        if (operador == Unaria.Operador.MENOS && operando instanceof Real real) {
            return AritmeticaReal.finito(-real.valor());
        }
        throw incompativel(operador.lexema(), operando, null);
    }

    /**
     * Divisão ou resto por zero constante (I-ZERO e F-ZERO). Vale mesmo quando o dividendo não
     * é constante: o defeito já é demonstrável com o divisor, como o índice constante fora do
     * vetor. Em duinë, -0.0 também é zero.
     */
    public static Optional<String> divisaoPorZero(Binaria.Operador operador, ValorConstante divisor) {
        boolean zero = (divisor instanceof Inteiro inteiro && inteiro.valor().signum() == 0)
                || (divisor instanceof Real real && real.valor() == 0.0f);
        if (!zero) {
            return Optional.empty();
        }
        return switch (operador) {
            case DIVISAO -> Optional.of("Divisão por zero");
            case RESTO -> Optional.of("Resto por zero");
            case SOMA, SUBTRACAO, MULTIPLICACAO, MENOR, MENOR_IGUAL, MAIOR, MAIOR_IGUAL, IGUAL, DIFERENTE, E, OU ->
                    Optional.empty();
        };
    }

    public static Avaliacao binaria(Binaria.Operador operador, ValorConstante esquerda, ValorConstante direita) {
        Optional<String> zero = divisaoPorZero(operador, direita);
        if (zero.isPresent()) {
            return Avaliacao.falha(zero.get());
        }
        if (esquerda instanceof Inteiro a && direita instanceof Inteiro b) {
            return AritmeticaInteira.binaria(operador, a, b);
        }
        if (esquerda instanceof Real a && direita instanceof Real b) {
            return AritmeticaReal.binaria(operador, a.valor(), b.valor());
        }
        if (esquerda instanceof Duracao a && direita instanceof Duracao b) {
            return duracoes(operador, a.milissegundos(), b.milissegundos());
        }
        if (esquerda instanceof Logico a && direita instanceof Logico b) {
            return logicos(operador, a.valor(), b.valor());
        }
        if (esquerda instanceof Nivel a && direita instanceof Nivel b) {
            return comparar(operador, a.alto() == b.alto() ? 0 : 1);
        }
        throw incompativel(operador.lexema(), esquerda, direita);
    }

    // Soma e subtração verificadas: resultado negativo ou acima de uint32_t é T-RANGE.
    private static Avaliacao duracoes(Binaria.Operador operador, long a, long b) {
        if (operador == Binaria.Operador.SOMA) {
            return duracaoVerificada(a + b);
        }
        if (operador == Binaria.Operador.SUBTRACAO) {
            return duracaoVerificada(a - b);
        }
        return comparar(operador, Long.compare(a, b));
    }

    private static Avaliacao duracaoVerificada(long milissegundos) {
        if (milissegundos < 0 || milissegundos > DURACAO_MAXIMA) {
            return Avaliacao.falha("Valor fora da faixa de lúmë: " + milissegundos);
        }
        return Avaliacao.ok(new Duracao(milissegundos));
    }

    // Com os dois lados constantes o curto-circuito não muda o valor, só o que é avaliado.
    private static Avaliacao logicos(Binaria.Operador operador, boolean a, boolean b) {
        return switch (operador) {
            case E -> Avaliacao.ok(new Logico(a && b));
            case OU -> Avaliacao.ok(new Logico(a || b));
            case IGUAL, DIFERENTE -> comparar(operador, a == b ? 0 : 1);
            case SOMA, SUBTRACAO, MULTIPLICACAO, DIVISAO, RESTO, MENOR, MENOR_IGUAL, MAIOR, MAIOR_IGUAL ->
                    throw new IllegalArgumentException("Operador " + operador.lexema() + " não existe em né_lambë");
        };
    }

    // Transforma o resultado de uma comparação (negativo, zero, positivo) em lógico.
    // Em tipos sem ordem (lógico, nível) só igualdade e diferença chegam aqui.
    static Avaliacao comparar(Binaria.Operador operador, int comparacao) {
        boolean resultado = switch (operador) {
            case MENOR -> comparacao < 0;
            case MENOR_IGUAL -> comparacao <= 0;
            case MAIOR -> comparacao > 0;
            case MAIOR_IGUAL -> comparacao >= 0;
            case IGUAL -> comparacao == 0;
            case DIFERENTE -> comparacao != 0;
            case SOMA, SUBTRACAO, MULTIPLICACAO, DIVISAO, RESTO, E, OU ->
                    throw new IllegalArgumentException("Não é comparação: " + operador.lexema());
        };
        return Avaliacao.ok(new Logico(resultado));
    }

    // ---- conversões ----

    /**
     * {@code tipo(valor)}, com destino inteiro ou duinë (seção 6.1.2). Inteiro para inteiro
     * confere a faixa sem truncar bits; duinë para inteiro trunca em direção a zero e confere
     * a faixa ({@code canat_min(255.9)} vale 255, {@code canat_min(256.0)} é I-RANGE); inteiro
     * para duinë arredonda para binary32.
     */
    public static Avaliacao converter(ValorConstante valor, TipoSemantico destino) {
        if (destino instanceof TipoInteiro inteiro && valor instanceof Inteiro origem) {
            return AritmeticaInteira.ajustar(origem.valor(), inteiro);
        }
        if (destino instanceof TipoInteiro inteiro && valor instanceof Real origem) {
            // BigDecimal(double) é exato e toBigInteger descarta a parte fracionária
            return AritmeticaInteira.ajustar(new BigDecimal(origem.valor()).toBigInteger(), inteiro);
        }
        if (destino == Basico.REAL && valor instanceof Inteiro origem) {
            // BigInteger.floatValue arredonda para o mais próximo, com empate para o par
            return AritmeticaReal.finito(origem.valor().floatValue());
        }
        if (destino == Basico.REAL && valor instanceof Real) {
            return Avaliacao.ok(valor);
        }
        throw new IllegalArgumentException("Conversão não numérica: " + valor + " para " + destino);
    }

    // ---- operações por bit ----

    /** Quantidade de posições de deslocamento fora de 0 a largura - 1 (B-SHIFT), se for o caso. */
    public static Optional<String> deslocamentoInvalido(int largura, BigInteger quantidade) {
        return AritmeticaInteira.deslocamentoInvalido(largura, quantidade);
    }

    /**
     * {@code ye_min<w>}, {@code heco_min<w>}, {@code heco_aba<w>}, {@code abá_min<w>},
     * {@code þarma_min<w>} e {@code forma_min<w>}. Os dados são canat_min&lt;w&gt;; a quantidade
     * do deslocamento aceita qualquer inteiro. O deslocamento à esquerda que perde bits ligados
     * é erro de faixa.
     */
    public static Avaliacao operacaoBits(OperacaoBits.Operador operador, int largura, ValorConstante primeiro,
                                         Optional<ValorConstante> segundo) {
        Inteiro dado = comoInteiro(operador.palavra(), primeiro);
        Optional<Inteiro> outro = segundo.map(valor -> comoInteiro(operador.palavra(), valor));
        return AritmeticaInteira.bits(operador, largura, dado, outro);
    }

    private static Inteiro comoInteiro(String operador, ValorConstante valor) {
        if (valor instanceof Inteiro inteiro) {
            return inteiro;
        }
        throw incompativel(operador, valor, null);
    }

    private static IllegalArgumentException incompativel(String operador, ValorConstante esquerda,
                                                         ValorConstante direita) {
        String operandos = direita == null ? esquerda.toString() : esquerda + " e " + direita;
        return new IllegalArgumentException("Operador " + operador + " não aceita " + operandos);
    }
}
