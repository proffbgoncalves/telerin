package br.edu.iff.telerin.semantica.tipo;

import static java.util.Objects.requireNonNull;

// Tipo de um recurso ou de um parâmetro de capacidade. Dois recursos de mesma capacidade
// têm o mesmo tipo; o pino fica na declaração (Simbolo.declaracao(), um Recurso), não no tipo.
public record TipoRecurso(Capacidade capacidade) implements TipoSemantico {

    public TipoRecurso {
        requireNonNull(capacidade, "capacidade");
    }

    @Override
    public String toString() {
        return capacidade.palavra();
    }
}
