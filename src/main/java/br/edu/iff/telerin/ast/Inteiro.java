package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

import java.math.BigInteger;

// Numeral inteiro escrito fora de uma expressão (largura, tamanho de vetor, pino, taxa serial,
// numerador e denominador de duração). Guarda o lexema, não um int: 99999999999 é aceito pelo
// lexer e só a semântica decide se serve.
public record Inteiro(Posicao posicao, String lexema) implements No {

    public Inteiro {
        requireNonNull(posicao, "posicao");
        requireNonNull(lexema, "lexema");
        valorDe(lexema);
    }

    public BigInteger valor() {
        return valorDe(lexema);
    }

    // Decimal, 0b binário ou 0x hexadecimal, as três formas de INT_LITERAL.
    public static BigInteger valorDe(String lexema) {
        if (lexema.startsWith("0b")) {
            return new BigInteger(lexema.substring(2), 2);
        }
        if (lexema.startsWith("0x")) {
            return new BigInteger(lexema.substring(2), 16);
        }
        return new BigInteger(lexema, 10);
    }
}
