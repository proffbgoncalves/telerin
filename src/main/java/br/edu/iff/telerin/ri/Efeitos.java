package br.edu.iff.telerin.ri;

import br.edu.iff.telerin.ast.AcessoVetor;
import br.edu.iff.telerin.ast.Atribuicao;
import br.edu.iff.telerin.ast.Chamada;
import br.edu.iff.telerin.ast.Funcao;
import br.edu.iff.telerin.ast.Nome;
import br.edu.iff.telerin.ast.No;
import br.edu.iff.telerin.ast.Programa;
import br.edu.iff.telerin.semantica.nomes.ResultadoNomes;
import br.edu.iff.telerin.semantica.recursos.Percurso;
import br.edu.iff.telerin.semantica.simbolo.Simbolo;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

// O que cada função pode alterar, contando as funções que ela chama. Como tudo é passado por valor,
// o que uma chamada altera fora dela são globais. A recursão é proibida (22.6), então a busca em
// profundidade sempre termina. Simbolo compara por identidade.
final class Efeitos {

    private final ResultadoNomes nomes;
    private final Map<Simbolo, Funcao> funcoes = new HashMap<>();
    private final Map<Simbolo, Set<Simbolo>> alterados = new HashMap<>();

    Efeitos(Programa programa, ResultadoNomes nomes) {
        this.nomes = nomes;
        programa.funcoes().forEach(funcao -> this.funcoes.put(this.simbolo(funcao), funcao));
    }

    // Os nomes em que a chamada pode escrever: os da função chamada e os das que ela chama.
    // Locais e parâmetros também entram, mas nunca coincidem com uma global.
    Set<Simbolo> alteradosPor(Chamada chamada) {
        Simbolo funcao = this.simbolo(chamada.funcao());
        Set<Simbolo> prontos = this.alterados.get(funcao);
        if (prontos != null) {
            return prontos;
        }
        Set<Simbolo> escritos = new HashSet<>();
        for (No no : Percurso.nos(this.funcoes.get(funcao).corpo())) {
            switch (no) {
                case Atribuicao atribuicao -> escritos.add(this.simbolo(switch (atribuicao.alvo()) {
                    case Nome nome -> nome;
                    case AcessoVetor acesso -> acesso.vetor();
                }));
                case Chamada interna -> escritos.addAll(this.alteradosPor(interna));
                default -> { }
            }
        }
        Set<Simbolo> resultado = Set.copyOf(escritos);
        this.alterados.put(funcao, resultado);
        return resultado;
    }

    private Simbolo simbolo(No no) {
        return this.nomes.simboloDe(no).orElseThrow(() ->
                new IllegalStateException("Sem símbolo para o nó em " + no.posicao() + ": " + no));
    }
}
