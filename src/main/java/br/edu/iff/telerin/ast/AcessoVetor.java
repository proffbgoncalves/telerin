package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

// vetor[índice]
public record AcessoVetor(Posicao posicao, Nome vetor, Expressao indice) implements Alvo {

    public AcessoVetor {
        requireNonNull(posicao, "posicao");
        requireNonNull(vetor, "vetor");
        requireNonNull(indice, "indice");
    }
}
