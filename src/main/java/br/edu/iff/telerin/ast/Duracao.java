package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

// lúmë(numerador, denominador): fração de segundo, como escrita.
public record Duracao(Posicao posicao, Inteiro numerador, Inteiro denominador) implements Expressao {

    public Duracao {
        requireNonNull(posicao, "posicao");
        requireNonNull(numerador, "numerador");
        requireNonNull(denominador, "denominador");
    }
}
