package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

import java.util.Optional;

// leper_car led = leper(13) : duimë;   O valor inicial (depois dos dois-pontos) é opcional aqui.
public record Recurso(Posicao posicao, TipoSimples tipo, Identificador nome, Pino pino,
                      Optional<Expressao> valorInicial) implements No {

    public Recurso {
        requireNonNull(posicao, "posicao");
        requireNonNull(tipo, "tipo");
        requireNonNull(nome, "nome");
        requireNonNull(pino, "pino");
        requireNonNull(valorInicial, "valorInicial");
        if (!tipo.base().recurso()) {
            throw new IllegalArgumentException("Recurso exige tipo de recurso: " + tipo.base().palavra());
        }
    }
}
