package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

import java.util.List;

// cava { ... }   A posição é a da palavra 'cava'. Não é comando: só aparece onde a gramática o pede.
public record Bloco(Posicao posicao, List<ItemBloco> itens) implements No {

    public Bloco {
        requireNonNull(posicao, "posicao");
        itens = List.copyOf(itens);
    }
}
