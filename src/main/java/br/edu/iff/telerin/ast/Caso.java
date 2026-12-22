package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

// car_min valor cava { ... }
public record Caso(Posicao posicao, Expressao valor, Bloco corpo) implements No {

    public Caso {
        requireNonNull(posicao, "posicao");
        requireNonNull(valor, "valor");
        requireNonNull(corpo, "corpo");
    }
}
