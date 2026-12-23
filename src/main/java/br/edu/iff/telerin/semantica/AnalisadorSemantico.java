package br.edu.iff.telerin.semantica;

import static java.util.Objects.requireNonNull;

import br.edu.iff.telerin.ast.Programa;
import br.edu.iff.telerin.semantica.nomes.ResolvedorNomes;
import br.edu.iff.telerin.semantica.nomes.ResultadoNomes;

// Roda as passadas semânticas na ordem e junta os diagnósticos, por posição.
// Com erro de nome para ali: as passadas seguintes exigem todos os nomes resolvidos.
public final class AnalisadorSemantico {

    private AnalisadorSemantico() {
    }

    public static ResultadoSemantico analisar(Programa programa) {
        requireNonNull(programa, "programa");
        ResultadoNomes nomes = ResolvedorNomes.resolver(programa);
        return new ResultadoSemantico(nomes, nomes.problemas());
    }
}
