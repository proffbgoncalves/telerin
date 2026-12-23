package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

import java.util.Optional;

// né_cava condição [han nome] cava { ... } [heco cava { ... }]
// 'han nome' é a forma de presença do opcional: o nome vale só no primeiro bloco.
public record Condicional(Posicao posicao, Expressao condicao, Optional<Identificador> vinculo,
                          Bloco entao, Optional<Bloco> senao) implements Comando {

    public Condicional {
        requireNonNull(posicao, "posicao");
        requireNonNull(condicao, "condicao");
        requireNonNull(vinculo, "vinculo");
        requireNonNull(entao, "entao");
        requireNonNull(senao, "senao");
    }
}
