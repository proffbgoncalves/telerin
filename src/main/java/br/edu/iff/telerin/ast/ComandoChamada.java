package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

// ela nome(argumentos);   A posição é a da palavra 'ela'; a chamada tem a sua.
public record ComandoChamada(Posicao posicao, Chamada chamada) implements Acao, ComandoSimples {

    public ComandoChamada {
        requireNonNull(posicao, "posicao");
        requireNonNull(chamada, "chamada");
    }
}
