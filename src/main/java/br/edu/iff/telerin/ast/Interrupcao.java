package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

// lanca;
public record Interrupcao(Posicao posicao) implements Comando {

    public Interrupcao {
        requireNonNull(posicao, "posicao");
    }
}
