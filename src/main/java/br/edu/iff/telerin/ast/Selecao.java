package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

import java.util.List;
import java.util.Optional;

// car_heco seletor cava { car_min valor cava {...} ... [heco cava {...}] }
public record Selecao(Posicao posicao, Expressao seletor, List<Caso> casos,
                      Optional<Bloco> padrao) implements Comando {

    public Selecao {
        requireNonNull(posicao, "posicao");
        requireNonNull(seletor, "seletor");
        casos = List.copyOf(casos);
        requireNonNull(padrao, "padrao");
        if (casos.isEmpty()) {
            throw new IllegalArgumentException("Seleção exige ao menos um caso");
        }
    }
}
