package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

// vola_minya;
public record Continuacao(Posicao posicao) implements Comando {

    public Continuacao {
        requireNonNull(posicao, "posicao");
    }
}
