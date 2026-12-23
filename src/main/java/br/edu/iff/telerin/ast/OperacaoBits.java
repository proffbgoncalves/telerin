package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

import java.util.Optional;

// ye_min<8>(a, b), abá_min<8>(a), þarma_min<8>(a, k) ...
// O complemento tem um argumento só (segundo vazio); as demais operações têm dois.
public record OperacaoBits(Posicao posicao, Operador operador, Inteiro largura, Expressao primeiro,
                           Optional<Expressao> segundo) implements Expressao {

    public enum Operador {
        E_BIT("ye_min"),
        OU_BIT("heco_min"),
        XOU_BIT("heco_aba"),
        COMPLEMENTO("abá_min"),
        DESLOCA_ESQUERDA("þarma_min"),
        DESLOCA_DIREITA("forma_min");

        private final String palavra;

        Operador(String palavra) {
            this.palavra = palavra;
        }

        public String palavra() {
            return palavra;
        }

        public boolean unario() {
            return this == COMPLEMENTO;
        }

        public boolean deslocamento() {
            return this == DESLOCA_ESQUERDA || this == DESLOCA_DIREITA;
        }
    }

    public OperacaoBits {
        requireNonNull(posicao, "posicao");
        requireNonNull(operador, "operador");
        requireNonNull(largura, "largura");
        requireNonNull(primeiro, "primeiro");
        requireNonNull(segundo, "segundo");
        if (operador.unario() == segundo.isPresent()) {
            throw new IllegalArgumentException("Aridade errada para " + operador.palavra());
        }
    }
}
