package br.edu.iff.telerin.semantica.recursos;

import br.edu.iff.telerin.semantica.Diagnostico;
import java.util.List;

// O que o verificador de recursos encontrou, em ordem de posição no arquivo (como ResultadoNomes).
public record ResultadoRecursos(List<Diagnostico> problemas) {

    public ResultadoRecursos {
        problemas = problemas.stream().sorted().toList();
    }

    public boolean semErros() {
        return this.problemas.isEmpty();
    }
}
