package br.edu.iff.telerin;

import br.edu.iff.telerin.ast.Funcao;
import br.edu.iff.telerin.ast.Nome;
import br.edu.iff.telerin.ast.Posicao;
import br.edu.iff.telerin.ast.Programa;
import br.edu.iff.telerin.semantica.nomes.ResultadoNomes;
import br.edu.iff.telerin.semantica.simbolo.Simbolo;
import java.io.PrintStream;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

// Tabela de símbolos (--simbolos), na ordem do arquivo. O escopo é "global" ou a rotina onde o
// nome foi declarado; a posição distingue nomes iguais em blocos irmãos da mesma rotina.
final class TabelaDeSimbolos {

    private static final Comparator<Posicao> ORDEM =
            Comparator.comparingInt(Posicao::linha).thenComparingInt(Posicao::coluna);
    private static final String FORMATO = "%-12s %-20s %-18s %-24s %s%n";

    private final Programa programa;
    private final ResultadoNomes nomes;

    TabelaDeSimbolos(Programa programa, ResultadoNomes nomes) {
        this.programa = programa;
        this.nomes = nomes;
    }

    void imprimir(PrintStream saida) {
        saida.printf(FORMATO, "ESCOPO", "NOME", "CATEGORIA", "TIPO", "POSIÇÃO");
        for (Simbolo simbolo : this.declarados()) {
            saida.printf(FORMATO, this.escopo(simbolo), simbolo.nome(), simbolo.categoria(), tipo(simbolo),
                    simbolo.declaracao().posicao());
        }
    }

    // O mapa de vínculos não tem ordem e traz também os usos (chave Nome).
    private List<Simbolo> declarados() {
        return this.nomes.vinculos().entrySet().stream()
                .filter(vinculo -> !(vinculo.getKey() instanceof Nome))
                .map(vinculo -> vinculo.getValue())
                .sorted(Comparator.comparing(simbolo -> simbolo.declaracao().posicao(), ORDEM))
                .toList();
    }

    // A última rotina que começa antes da declaração é a que a contém.
    private String escopo(Simbolo simbolo) {
        if (this.nomes.simbolosGlobais().contains(simbolo)) {
            return "global";
        }
        Posicao posicao = simbolo.declaracao().posicao();
        if (ORDEM.compare(posicao, this.programa.vola().posicao()) > 0) {
            return "vola";
        }
        if (ORDEM.compare(posicao, this.programa.minya().posicao()) > 0) {
            return "minya";
        }
        return this.programa.funcoes().stream()
                .filter(funcao -> ORDEM.compare(posicao, funcao.posicao()) > 0)
                .reduce((anterior, seguinte) -> seguinte)
                .map(Funcao::nome)
                .orElseThrow(() -> new IllegalStateException("Símbolo sem escopo: " + simbolo))
                .texto();
    }

    // Função e procedimento mostram a assinatura: (canat, canat) -> canat
    private static String tipo(Simbolo simbolo) {
        if (!simbolo.chamavel()) {
            return simbolo.tipo().toString();
        }
        return simbolo.parametros().stream().map(parametro -> parametro.tipo().toString())
                .collect(Collectors.joining(", ", "(", ") -> " + simbolo.tipo()));
    }
}
