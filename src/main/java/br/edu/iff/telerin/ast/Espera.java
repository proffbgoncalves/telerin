package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

// ela lúmë_dammë duração;
public record Espera(Posicao posicao, Expressao duracao) implements Acao {

    public Espera {
        requireNonNull(posicao, "posicao");
        requireNonNull(duracao, "duracao");
    }
}
