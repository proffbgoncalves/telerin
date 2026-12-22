package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

// [elemento ; tamanho]. O tamanho fica como escrito: 0 ou 300 chegam à semântica.
public record TipoVetor(Posicao posicao, TipoSimples elemento, Inteiro tamanho) implements TipoEscrito {

    public TipoVetor {
        requireNonNull(posicao, "posicao");
        requireNonNull(elemento, "elemento");
        requireNonNull(tamanho, "tamanho");
    }
}
