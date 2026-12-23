package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

// abá x  /  -x
public record Unaria(Posicao posicao, Operador operador, Expressao operando) implements Expressao {

    public enum Operador {
        NEGACAO_LOGICA("abá"),
        MENOS("-");

        private final String lexema;

        Operador(String lexema) {
            this.lexema = lexema;
        }

        public String lexema() {
            return lexema;
        }
    }

    public Unaria {
        requireNonNull(posicao, "posicao");
        requireNonNull(operador, "operador");
        requireNonNull(operando, "operando");
    }
}
