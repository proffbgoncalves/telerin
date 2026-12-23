package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

import java.util.Optional;

// vola_delia (início; condição; atualização) cava { ... }   As três partes são opcionais.
public record Para(Posicao posicao, Optional<InicioPara> inicio, Optional<Expressao> condicao,
                   Optional<ComandoSimples> atualizacao, Bloco corpo) implements Comando {

    public Para {
        requireNonNull(posicao, "posicao");
        requireNonNull(inicio, "inicio");
        requireNonNull(condicao, "condicao");
        requireNonNull(atualizacao, "atualizacao");
        requireNonNull(corpo, "corpo");
    }
}
