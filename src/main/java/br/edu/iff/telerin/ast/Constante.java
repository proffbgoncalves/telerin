package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

// glanna tipo nome = valor;   A posição é a da palavra 'glanna'.
public record Constante(Posicao posicao, TipoEscrito tipo, Identificador nome,
                        Expressao valor) implements Declaracao {

    public Constante {
        requireNonNull(posicao, "posicao");
        requireNonNull(tipo, "tipo");
        requireNonNull(nome, "nome");
        requireNonNull(valor, "valor");
    }
}
