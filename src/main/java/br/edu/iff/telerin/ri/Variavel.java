package br.edu.iff.telerin.ri;

import static java.util.Objects.requireNonNull;

import br.edu.iff.telerin.semantica.tipo.TipoSemantico;

// Um lugar com nome. Dois blocos irmãos podem declarar o mesmo nome, então duas variáveis só são a
// mesma se forem o mesmo objeto (como em Simbolo).
public record Variavel(String nome, TipoSemantico tipo, Especie especie) implements Valor {

    public enum Especie {
        GLOBAL,
        LOCAL,
        PARAMETRO,
        CONSTANTE,
        RECURSO,
        TEMPORARIO // criado pela tradução; não existe no fonte
    }

    public Variavel {
        requireNonNull(nome, "nome");
        requireNonNull(tipo, "tipo");
        requireNonNull(especie, "especie");
    }

    // Só uma global muda durante uma chamada: a linguagem passa tudo por valor.
    public boolean mudaEmChamada() {
        return this.especie == Especie.GLOBAL;
    }

    @Override
    public boolean equals(Object outro) {
        return this == outro;
    }

    @Override
    public int hashCode() {
        return System.identityHashCode(this);
    }
}
