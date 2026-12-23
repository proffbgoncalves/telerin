package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

// minya_lambë taxa;   A taxa fica como escrita; a semântica confere se é uma das aceitas.
public record InicioSerial(Posicao posicao, Inteiro taxa) implements Comando {

    public InicioSerial {
        requireNonNull(posicao, "posicao");
        requireNonNull(taxa, "taxa");
    }
}
