package br.edu.iff.telerin.semantica;

import static java.util.Objects.requireNonNull;

import br.edu.iff.telerin.semantica.nomes.ResultadoNomes;
import java.util.List;

// O que a análise semântica entrega: os símbolos e os problemas de todas as passadas,
// em ordem de posição no arquivo.
public record ResultadoSemantico(ResultadoNomes nomes, List<Diagnostico> problemas) {

    public ResultadoSemantico {
        requireNonNull(nomes, "nomes");
        problemas = problemas.stream().sorted().toList();
    }

    public boolean semErros() {
        return this.problemas.isEmpty();
    }
}
