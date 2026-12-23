package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

import java.util.Optional;

// Variável global (inicializador opcional) ou local (sempre com inicializador).
public record Variavel(Posicao posicao, TipoEscrito tipo, Identificador nome,
                       Optional<Expressao> inicializador) implements Declaracao, InicioPara {

    public Variavel {
        requireNonNull(posicao, "posicao");
        requireNonNull(tipo, "tipo");
        requireNonNull(nome, "nome");
        requireNonNull(inicializador, "inicializador");
    }
}
