package br.edu.iff.telerin.semantica;

import static java.util.Objects.requireNonNull;

import br.edu.iff.telerin.ast.Programa;
import br.edu.iff.telerin.semantica.fluxo.VerificadorFluxo;
import br.edu.iff.telerin.semantica.nomes.ResolvedorCorpos;
import br.edu.iff.telerin.semantica.nomes.ResultadoNomes;
import br.edu.iff.telerin.semantica.recursos.VerificadorRecursos;
import br.edu.iff.telerin.semantica.tipos.ResultadoTipos;
import br.edu.iff.telerin.semantica.tipos.VerificadorComandos;
import br.edu.iff.telerin.semantica.tipos.VerificadorTipos;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// Roda as passadas semânticas na ordem e junta os diagnósticos, por posição.
// Com erro de nome para ali: as passadas seguintes exigem todos os nomes resolvidos.
public final class AnalisadorSemantico {

    private AnalisadorSemantico() {
    }

    public static ResultadoSemantico analisar(Programa programa) {
        requireNonNull(programa, "programa");
        ResultadoNomes nomes = ResolvedorCorpos.resolver(programa);
        if (!nomes.semErrosDeNomes()) {
            return new ResultadoSemantico(nomes, Optional.empty(), nomes.problemas());
        }
        List<Diagnostico> problemas = new ArrayList<>(VerificadorFluxo.verificar(programa, nomes));
        VerificadorTipos.Sessao sessao = VerificadorTipos.sessao(nomes);
        sessao.verificarGlobais(programa);
        // antes dos recursos: é aqui que as constantes locais ganham valor
        VerificadorComandos.verificar(programa, nomes, sessao);
        problemas.addAll(new VerificadorRecursos().verificar(programa, nomes, sessao).problemas());
        ResultadoTipos tipos = sessao.resultado();
        problemas.addAll(tipos.problemas());
        return new ResultadoSemantico(nomes, Optional.of(tipos), problemas);
    }
}
