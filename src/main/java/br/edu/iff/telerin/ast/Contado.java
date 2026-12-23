package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

// vola_canat contagem cava { ... }
public record Contado(Posicao posicao, Expressao contagem, Bloco corpo) implements Comando {

    public Contado {
        requireNonNull(posicao, "posicao");
        requireNonNull(contagem, "contagem");
        requireNonNull(corpo, "corpo");
    }
}
