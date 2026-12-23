package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

import java.util.Optional;

// auta [valor];
public record Retorno(Posicao posicao, Optional<Expressao> valor) implements Comando {

    public Retorno {
        requireNonNull(posicao, "posicao");
        requireNonNull(valor, "valor");
    }
}
