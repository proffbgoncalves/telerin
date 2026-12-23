package br.edu.iff.telerin.ri;

import static java.util.Objects.requireNonNull;

import br.edu.iff.telerin.semantica.constantes.ValorConstante;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;

// Um valor que a análise semântica já calculou.
public record Imediato(ValorConstante valor, TipoSemantico tipo) implements Valor {

    public Imediato {
        requireNonNull(valor, "valor");
        requireNonNull(tipo, "tipo");
    }
}
