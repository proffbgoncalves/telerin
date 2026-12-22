package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

// tipo(expressão), com tipo numérico: canat(x), canat_min<8>(x), duinë(x).
public record Conversao(Posicao posicao, TipoSimples destino, Expressao operando) implements Expressao {

    public Conversao {
        requireNonNull(posicao, "posicao");
        requireNonNull(destino, "destino");
        requireNonNull(operando, "operando");
        if (!destino.base().numerico()) {
            throw new IllegalArgumentException("Conversão exige tipo numérico: " + destino.base().palavra());
        }
    }
}
