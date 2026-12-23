package br.edu.iff.telerin.semantica.fluxo;

import br.edu.iff.telerin.ast.Chamada;
import br.edu.iff.telerin.ast.Funcao;
import br.edu.iff.telerin.ast.No;
import br.edu.iff.telerin.ast.Programa;
import br.edu.iff.telerin.semantica.Diagnostico;
import br.edu.iff.telerin.semantica.nomes.ResultadoNomes;
import br.edu.iff.telerin.semantica.recursos.Percurso;
import br.edu.iff.telerin.semantica.simbolo.Simbolo;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

// Quem chama quem, para achar recursão direta e indireta (seção 22.6). Busca em profundidade:
// chamada para uma função que ainda está em visita fecha um ciclo.
final class GrafoDeChamadas {

    // função -> (função chamada -> primeira chamada a ela no corpo). Simbolo compara por identidade.
    private final Map<Simbolo, Map<Simbolo, Chamada>> chamadas = new LinkedHashMap<>();
    private final List<Simbolo> emVisita = new ArrayList<>();
    private final Set<Simbolo> concluidas = new HashSet<>();
    private final List<Diagnostico> problemas = new ArrayList<>();

    private GrafoDeChamadas() {
    }

    // Um diagnóstico por chamada que fecha ciclo, na posição dela.
    static List<Diagnostico> recursoes(Programa programa, ResultadoNomes nomes) {
        GrafoDeChamadas grafo = new GrafoDeChamadas();
        for (Funcao funcao : programa.funcoes()) {
            grafo.chamadas.put(vinculo(funcao, nomes), chamadasDe(funcao, nomes));
        }
        grafo.chamadas.keySet().forEach(grafo::visitar);
        return grafo.problemas;
    }

    private static Map<Simbolo, Chamada> chamadasDe(Funcao funcao, ResultadoNomes nomes) {
        Map<Simbolo, Chamada> feitas = new LinkedHashMap<>();
        for (No no : Percurso.nos(funcao.corpo())) {
            if (no instanceof Chamada chamada) {
                feitas.putIfAbsent(vinculo(chamada.funcao(), nomes), chamada);
            }
        }
        return feitas;
    }

    private static Simbolo vinculo(No no, ResultadoNomes nomes) {
        return nomes.simboloDe(no).orElseThrow(() -> new IllegalStateException("Sem vínculo: " + no));
    }

    private void visitar(Simbolo funcao) {
        if (this.concluidas.contains(funcao)) {
            return;
        }
        this.emVisita.add(funcao);
        this.chamadas.get(funcao).forEach((chamada, no) -> {
            int inicio = this.emVisita.indexOf(chamada);
            if (inicio >= 0) {
                this.problemas.add(new Diagnostico(no.posicao(), "Recursão proibida: " + this.ciclo(inicio)));
            } else {
                this.visitar(chamada);
            }
        });
        this.emVisita.removeLast();
        this.concluidas.add(funcao);
    }

    // a -> b -> a: do ponto do caminho em que o ciclo começa até voltar a ele.
    private String ciclo(int inicio) {
        List<Simbolo> caminho = this.emVisita.subList(inicio, this.emVisita.size());
        return Stream.concat(caminho.stream(), Stream.of(caminho.getFirst()))
                .map(Simbolo::nome)
                .collect(Collectors.joining(" -> "));
    }
}
