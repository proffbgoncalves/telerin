package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

import java.util.List;

// car tipo nome(parametros) cava { ... }   O retorno aba_car marca um procedimento.
public record Funcao(Posicao posicao, TipoEscrito retorno, Identificador nome,
                     List<Parametro> parametros, Bloco corpo) implements No {

    public Funcao {
        requireNonNull(posicao, "posicao");
        requireNonNull(retorno, "retorno");
        requireNonNull(nome, "nome");
        parametros = List.copyOf(parametros);
        requireNonNull(corpo, "corpo");
    }
}
