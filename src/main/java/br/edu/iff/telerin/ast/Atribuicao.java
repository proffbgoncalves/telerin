package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

// alvo = valor;   Atribuição é comando, nunca expressão.
public record Atribuicao(Posicao posicao, Alvo alvo, Expressao valor) implements ComandoSimples {

    public Atribuicao {
        requireNonNull(posicao, "posicao");
        requireNonNull(alvo, "alvo");
        requireNonNull(valor, "valor");
    }
}
