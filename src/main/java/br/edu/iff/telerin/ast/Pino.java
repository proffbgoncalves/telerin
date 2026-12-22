package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

// leper(13) ou leper_duinë(0), como escrito no bloco hauda.
public record Pino(Posicao posicao, Tipo tipo, Inteiro numero) implements No {

    public enum Tipo {
        DIGITAL("leper"),
        ANALOGICO("leper_duinë");

        private final String palavra;

        Tipo(String palavra) {
            this.palavra = palavra;
        }

        public String palavra() {
            return palavra;
        }
    }

    public Pino {
        requireNonNull(posicao, "posicao");
        requireNonNull(tipo, "tipo");
        requireNonNull(numero, "numero");
    }
}
