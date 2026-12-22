package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

// esquerda operador direita. A precedência já está na forma da árvore; parênteses não geram nó.
// posicao é o início do operando esquerdo; posicaoOperador é onde está o operador, que é para onde
// apontam os diagnósticos de operação (faixa, divisão por zero), como pede o enunciado (22.7).
public record Binaria(Posicao posicao, Operador operador, Posicao posicaoOperador, Expressao esquerda,
                      Expressao direita) implements Expressao {

    public enum Operador {
        SOMA("+"),
        SUBTRACAO("-"),
        MULTIPLICACAO("*"),
        DIVISAO("/"),
        RESTO("%"),
        MENOR("<"),
        MENOR_IGUAL("<="),
        MAIOR(">"),
        MAIOR_IGUAL(">="),
        IGUAL("=="),
        DIFERENTE("!="),
        E("ye"),
        OU("heco_ye");

        private final String lexema;

        Operador(String lexema) {
            this.lexema = lexema;
        }

        public String lexema() {
            return lexema;
        }

        public boolean aritmetico() {
            return ordinal() <= RESTO.ordinal();
        }

        // Ordem e igualdade juntas (< <= > >= == !=). Para só ordem, use ordem().
        public boolean relacional() {
            return ordinal() > RESTO.ordinal() && ordinal() <= DIFERENTE.ordinal();
        }

        // Só < <= > >=: a igualdade também aceita lógicos e níveis, a ordem não (22.3).
        public boolean ordem() {
            return this.relacional() && !this.igualdade();
        }

        public boolean igualdade() {
            return this == IGUAL || this == DIFERENTE;
        }

        public boolean logico() {
            return this == E || this == OU;
        }
    }

    public Binaria {
        requireNonNull(posicao, "posicao");
        requireNonNull(operador, "operador");
        requireNonNull(posicaoOperador, "posicaoOperador");
        requireNonNull(esquerda, "esquerda");
        requireNonNull(direita, "direita");
    }
}
