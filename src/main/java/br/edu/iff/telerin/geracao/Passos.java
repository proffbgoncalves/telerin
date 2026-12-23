package br.edu.iff.telerin.geracao;

import br.edu.iff.telerin.ri.Instrucao;
import java.util.ArrayList;
import java.util.List;

// Todas as instruções de um corpo, inclusive as que estão dentro de decisões e laços.
final class Passos {

    private Passos() {
    }

    static List<Instrucao> todos(List<Instrucao> corpo) {
        List<Instrucao> todos = new ArrayList<>();
        juntar(corpo, todos);
        return todos;
    }

    private static void juntar(List<Instrucao> corpo, List<Instrucao> todos) {
        for (Instrucao passo : corpo) {
            todos.add(passo);
            switch (passo) {
                case Instrucao.Decisao decisao -> {
                    juntar(decisao.entao(), todos);
                    juntar(decisao.senao(), todos);
                }
                case Instrucao.Escopo escopo -> juntar(escopo.corpo(), todos);
                case Instrucao.Laco laco -> {
                    juntar(laco.antes(), todos);
                    juntar(laco.corpo(), todos);
                    juntar(laco.depois(), todos);
                }
                default -> {
                    // as demais não contêm outras instruções
                }
            }
        }
    }
}
