package br.edu.iff.telerin.semantica.constantes;

import br.edu.iff.telerin.ast.Binaria;
import br.edu.iff.telerin.ast.OperacaoBits;
import br.edu.iff.telerin.semantica.constantes.ValorConstante.Inteiro;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import java.math.BigInteger;
import java.util.Optional;

// Inteiros de largura e sinal exatos, calculados com BigInteger: não há aritmética modular
// nem dependência dos tipos int e long de Java. Cada operação é conferida na faixa do seu
// tipo antes da próxima (seção 22.3). Os operandos já chegam com tipos iguais (a regra de
// tipos garante) e divisor zero já foi tratado por AvaliadorConstante.
final class AritmeticaInteira {

    private static final BigInteger MENOS_UM = BigInteger.ONE.negate();

    private AritmeticaInteira() {
    }

    // O resultado bruto só vale se couber no tipo.
    static Avaliacao ajustar(BigInteger bruto, TipoInteiro tipo) {
        if (!tipo.cabe(bruto)) {
            return Avaliacao.falha("Valor fora da faixa de " + tipo + ": " + NumeroEmMensagem.de(bruto));
        }
        return Avaliacao.ok(new Inteiro(bruto, tipo));
    }

    static Avaliacao negar(Inteiro operando) {
        return ajustar(operando.valor().negate(), operando.tipo());
    }

    static Avaliacao binaria(Binaria.Operador operador, Inteiro esquerda, Inteiro direita) {
        if (!esquerda.tipo().equals(direita.tipo())) {
            throw new IllegalArgumentException("Operandos de tipos diferentes: "
                    + esquerda.tipo() + " e " + direita.tipo());
        }
        TipoInteiro tipo = esquerda.tipo();
        BigInteger a = esquerda.valor();
        BigInteger b = direita.valor();
        return switch (operador) {
            case SOMA -> ajustar(a.add(b), tipo);
            case SUBTRACAO -> ajustar(a.subtract(b), tipo);
            case MULTIPLICACAO -> ajustar(a.multiply(b), tipo);
            // BigInteger trunca em direção a zero e o resto leva o sinal do dividendo,
            // que é a identidade x = (x / y) * y + x % y exigida pela linguagem.
            case DIVISAO -> ajustar(a.divide(b), tipo);
            case RESTO -> resto(a, b, tipo);
            case MENOR, MENOR_IGUAL, MAIOR, MAIOR_IGUAL, IGUAL, DIFERENTE ->
                    AvaliadorConstante.comparar(operador, a.compareTo(b));
            case E, OU -> throw new IllegalArgumentException("Operador " + operador.lexema() + " não existe em inteiros");
        };
    }

    // O resto do menor valor com sinal por -1 vale 0 em matemática, mas a linguagem o
    // trata como I-RANGE, igual à divisão (seção 22.3).
    private static Avaliacao resto(BigInteger a, BigInteger b, TipoInteiro tipo) {
        if (tipo.comSinal() && a.equals(tipo.minimo()) && b.equals(MENOS_UM)) {
            return Avaliacao.falha("Resto fora da faixa de " + tipo + ": " + a + " % " + b);
        }
        return ajustar(a.remainder(b), tipo);
    }

    // Quantidade de posições do deslocamento: de 0 a largura - 1 (B-SHIFT).
    static Optional<String> deslocamentoInvalido(int largura, BigInteger quantidade) {
        if (quantidade.signum() < 0 || quantidade.compareTo(BigInteger.valueOf(largura)) >= 0) {
            return Optional.of("Deslocamento fora do intervalo 0 a " + (largura - 1) + ": "
                    + NumeroEmMensagem.de(quantidade));
        }
        return Optional.empty();
    }

    // Operações por bit em canat_min<largura>. 'segundo' é o outro dado (e, ou, xou) ou a
    // quantidade de posições (deslocamentos, de qualquer tipo inteiro); o complemento não tem.
    static Avaliacao bits(OperacaoBits.Operador operador, int largura, Inteiro primeiro,
                          Optional<Inteiro> segundo) {
        TipoInteiro tipo = new TipoInteiro(false, largura);
        BigInteger a = primeiro.valor();
        return switch (operador) {
            case COMPLEMENTO -> Avaliacao.ok(new Inteiro(a.xor(tipo.maximo()), tipo));
            case E_BIT -> Avaliacao.ok(new Inteiro(a.and(operandoDe(segundo)), tipo));
            case OU_BIT -> Avaliacao.ok(new Inteiro(a.or(operandoDe(segundo)), tipo));
            case XOU_BIT -> Avaliacao.ok(new Inteiro(a.xor(operandoDe(segundo)), tipo));
            case DESLOCA_ESQUERDA -> deslocar(a, operandoDe(segundo), tipo, true);
            case DESLOCA_DIREITA -> deslocar(a, operandoDe(segundo), tipo, false);
        };
    }

    // À esquerda, o que passar de 'largura' bits é perda de bits e vira erro de faixa;
    // à direita, os bits que saem somem e entram zeros.
    private static Avaliacao deslocar(BigInteger valor, BigInteger quantidade, TipoInteiro tipo,
                                      boolean paraEsquerda) {
        Optional<String> invalido = deslocamentoInvalido(tipo.largura(), quantidade);
        if (invalido.isPresent()) {
            return Avaliacao.falha(invalido.get());
        }
        int posicoes = quantidade.intValueExact();
        return paraEsquerda
                ? ajustar(valor.shiftLeft(posicoes), tipo)
                : Avaliacao.ok(new Inteiro(valor.shiftRight(posicoes), tipo));
    }

    private static BigInteger operandoDe(Optional<Inteiro> segundo) {
        return segundo.orElseThrow(() -> new IllegalArgumentException("Falta o segundo operando")).valor();
    }
}
