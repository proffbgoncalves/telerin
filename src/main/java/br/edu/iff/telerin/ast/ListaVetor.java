package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

import java.util.List;

// [a, b, c]
public record ListaVetor(Posicao posicao, List<Expressao> elementos) implements Expressao {

    public ListaVetor {
        requireNonNull(posicao, "posicao");
        elementos = List.copyOf(elementos);
    }
}
