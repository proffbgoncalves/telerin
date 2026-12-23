package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

// ela car_duimë valor han recurso;  /  ela car_duinë valor han recurso;
public record EscritaRecurso(Posicao posicao, Modo modo, Expressao valor, Nome recurso) implements Acao {

    public enum Modo {
        DIGITAL("car_duimë"),
        PWM("car_duinë");

        private final String palavra;

        Modo(String palavra) {
            this.palavra = palavra;
        }

        public String palavra() {
            return palavra;
        }
    }

    public EscritaRecurso {
        requireNonNull(posicao, "posicao");
        requireNonNull(modo, "modo");
        requireNonNull(valor, "valor");
        requireNonNull(recurso, "recurso");
    }
}
