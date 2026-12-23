package br.edu.iff.telerin.ri;

import static java.util.Objects.requireNonNull;

import br.edu.iff.telerin.ast.Posicao;
import java.util.List;

// O que uma operação pode provocar em execução e a posição que a linha ERR informa: o operador ou o
// acesso no fonte Telerin. A operação sem Falha não tem como falhar e não precisa de verificação.
public record Falha(List<CodigoErro> codigos, Posicao posicao) {

    public Falha {
        codigos = List.copyOf(codigos);
        requireNonNull(posicao, "posicao");
        if (codigos.isEmpty()) {
            throw new IllegalArgumentException("Falha sem código");
        }
    }

    public static Falha em(Posicao posicao, CodigoErro... codigos) {
        return new Falha(List.of(codigos), posicao);
    }
}
