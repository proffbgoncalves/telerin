package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

public record Parametro(Posicao posicao, TipoEscrito tipo, Identificador nome) implements No {

    public Parametro {
        requireNonNull(posicao, "posicao");
        requireNonNull(tipo, "tipo");
        requireNonNull(nome, "nome");
    }
}
