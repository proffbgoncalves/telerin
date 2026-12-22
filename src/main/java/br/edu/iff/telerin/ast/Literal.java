package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

import java.math.BigInteger;

// Literal como escrito: o lexema fica intacto (texto com aspas e escapes, real com expoente).
// O significado, a faixa e o arredondamento ficam para a semântica.
public record Literal(Posicao posicao, Categoria categoria, String lexema) implements Expressao {

    public enum Categoria {
        INTEIRO,
        REAL,
        TEXTO,
        VERDADEIRO,  // né
        FALSO,       // aba_né
        ALTO,        // duimë
        BAIXO        // dammë
    }

    public Literal {
        requireNonNull(posicao, "posicao");
        requireNonNull(categoria, "categoria");
        requireNonNull(lexema, "lexema");
        if (categoria == Categoria.INTEIRO) {
            Inteiro.valorDe(lexema);
        }
    }

    public BigInteger valorInteiro() {
        if (categoria != Categoria.INTEIRO) {
            throw new IllegalStateException("Literal não é inteiro: " + categoria);
        }
        return Inteiro.valorDe(lexema);
    }
}
