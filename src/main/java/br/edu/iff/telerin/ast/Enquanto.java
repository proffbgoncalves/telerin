package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

// vola_né condição cava { ... }
public record Enquanto(Posicao posicao, Expressao condicao, Bloco corpo) implements Comando {

    public Enquanto {
        requireNonNull(posicao, "posicao");
        requireNonNull(condicao, "condicao");
        requireNonNull(corpo, "corpo");
    }
}
