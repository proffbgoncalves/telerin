package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

// ela pet / pet_lanca / pet_min expressão;
public record Impressao(Posicao posicao, Modo modo, Expressao valor) implements Acao {

    public enum Modo {
        IMPRIME("pet"),
        IMPRIME_LINHA("pet_lanca"),
        ESCREVE_BYTE("pet_min");

        private final String palavra;

        Modo(String palavra) {
            this.palavra = palavra;
        }

        public String palavra() {
            return palavra;
        }
    }

    public Impressao {
        requireNonNull(posicao, "posicao");
        requireNonNull(modo, "modo");
        requireNonNull(valor, "valor");
    }
}
