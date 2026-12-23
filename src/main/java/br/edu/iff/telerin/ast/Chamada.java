package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

import java.util.List;

// nome(argumentos), dentro de expressão ou depois de 'ela'.
public record Chamada(Posicao posicao, Nome funcao, List<Expressao> argumentos) implements Expressao {

    public Chamada {
        requireNonNull(posicao, "posicao");
        requireNonNull(funcao, "funcao");
        argumentos = List.copyOf(argumentos);
    }
}
