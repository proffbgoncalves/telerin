package br.edu.iff.telerin;

import br.edu.iff.telerin.ast.Programa;
import br.edu.iff.telerin.ri.ProgramaRi;
import br.edu.iff.telerin.ri.Tradutor;
import br.edu.iff.telerin.semantica.AnalisadorSemantico;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

// Do texto Telerin à AST, para os testes em que escrever o programa é mais claro que montar os nós.
public final class Fonte {

    private Fonte() {
    }

    public static Programa ast(String... linhas) {
        ByteArrayOutputStream erros = new ByteArrayOutputStream();
        AnaliseSintatica analise = new AnaliseSintatica(String.join("\n", linhas), "teste.tel",
                new PrintStream(erros, true, StandardCharsets.UTF_8));
        return analise.programa().map(ConstrutorAst::construir)
                .orElseThrow(() -> new AssertionError("O teste não passou do parser: "
                        + erros.toString(StandardCharsets.UTF_8)));
    }

    // A representação de um programa sem erros.
    public static ProgramaRi ri(String... linhas) {
        Programa programa = ast(linhas);
        return Tradutor.traduzir(programa, AnalisadorSemantico.analisar(programa));
    }
}
