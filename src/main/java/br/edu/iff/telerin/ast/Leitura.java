package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

import java.util.Optional;

// mapa_duimë recurso, mapa_duinë recurso, mapa e lúmë_min. Só as duas primeiras nomeiam um recurso.
public record Leitura(Posicao posicao, Tipo tipo, Optional<Nome> recurso) implements Expressao {

    public enum Tipo {
        DIGITAL("mapa_duimë"),
        ANALOGICA("mapa_duinë"),
        SERIAL("mapa"),
        RELOGIO("lúmë_min");

        private final String palavra;

        Tipo(String palavra) {
            this.palavra = palavra;
        }

        public String palavra() {
            return palavra;
        }

        public boolean exigeRecurso() {
            return this == DIGITAL || this == ANALOGICA;
        }
    }

    public Leitura {
        requireNonNull(posicao, "posicao");
        requireNonNull(tipo, "tipo");
        requireNonNull(recurso, "recurso");
        if (tipo.exigeRecurso() != recurso.isPresent()) {
            throw new IllegalArgumentException("Recurso incompatível com " + tipo.palavra());
        }
    }
}
