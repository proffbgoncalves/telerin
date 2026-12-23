package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

// vola_car cava { ... } vola_né condição;
public record Faca(Posicao posicao, Bloco corpo, Expressao condicao) implements Comando {

    public Faca {
        requireNonNull(posicao, "posicao");
        requireNonNull(corpo, "corpo");
        requireNonNull(condicao, "condicao");
    }
}
