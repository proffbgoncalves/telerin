package br.edu.iff.telerin.semantica;

import static java.util.Objects.requireNonNull;

import br.edu.iff.telerin.semantica.nomes.ResultadoNomes;
import br.edu.iff.telerin.semantica.tipos.ResultadoTipos;
import java.util.List;
import java.util.Optional;

// O que a análise semântica entrega: os símbolos, os tipos e os problemas de todas as passadas, em
// ordem de posição no arquivo. Com erro de nome não há tipos: as passadas seguintes não rodaram.
public record ResultadoSemantico(ResultadoNomes nomes, Optional<ResultadoTipos> tipos,
                                 List<Diagnostico> problemas) {

    public ResultadoSemantico {
        requireNonNull(nomes, "nomes");
        requireNonNull(tipos, "tipos");
        problemas = problemas.stream().sorted().toList();
    }

    public boolean semErros() {
        return this.problemas.isEmpty();
    }
}
