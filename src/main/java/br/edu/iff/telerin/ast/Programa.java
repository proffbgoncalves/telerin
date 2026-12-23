package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

import java.util.List;

// hauda { recursos }, globais, funções, minya e vola, nessa ordem.
public record Programa(Posicao posicao, List<Recurso> recursos, List<Declaracao> globais,
                       List<Funcao> funcoes, Bloco minya, Bloco vola) implements No {

    public Programa {
        requireNonNull(posicao, "posicao");
        recursos = List.copyOf(recursos);
        globais = List.copyOf(globais);
        funcoes = List.copyOf(funcoes);
        requireNonNull(minya, "minya");
        requireNonNull(vola, "vola");
    }
}
