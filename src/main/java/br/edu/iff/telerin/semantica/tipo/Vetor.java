package br.edu.iff.telerin.semantica.tipo;

import static java.util.Objects.requireNonNull;

// [elemento; tamanho], de 1 a 256 elementos. Quem converte o tipo escrito já reportou os
// tamanhos fora disso e usa ERRO no lugar.
public record Vetor(TipoSemantico elemento, int tamanho) implements TipoSemantico {

    public static final int TAMANHO_MAXIMO = 256;

    public Vetor {
        requireNonNull(elemento, "elemento");
        if (tamanho < 1 || tamanho > TAMANHO_MAXIMO) {
            throw new IllegalArgumentException("Tamanho de vetor inválido: " + tamanho);
        }
    }

    @Override
    public String toString() {
        return "[" + elemento + "; " + tamanho + "]";
    }
}
