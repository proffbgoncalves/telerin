package br.edu.iff.telerin.ri;

import static java.util.Objects.requireNonNull;

import br.edu.iff.telerin.ast.AcessoVetor;
import br.edu.iff.telerin.ast.Chamada;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.ast.No;
import br.edu.iff.telerin.ast.Programa;
import br.edu.iff.telerin.semantica.constantes.ValorConstante;
import br.edu.iff.telerin.semantica.nomes.ResultadoNomes;
import br.edu.iff.telerin.semantica.recursos.Percurso;
import br.edu.iff.telerin.semantica.simbolo.Simbolo;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import br.edu.iff.telerin.semantica.tipos.ResultadoTipos;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

// O que a tradução consulta: os resultados da semântica, o que cada função altera e a variável
// criada para cada símbolo. Só serve para um programa sem erros, então uma informação que falta é
// defeito do compilador.
final class Ambiente {

    private final ResultadoNomes nomes;
    private final ResultadoTipos tipos;
    private final Efeitos efeitos;
    private final Map<Simbolo, Variavel> variaveis = new HashMap<>();
    private final Map<Variavel, Simbolo> simbolos = new HashMap<>(); // Variavel compara por identidade

    Ambiente(Programa programa, ResultadoNomes nomes, ResultadoTipos tipos) {
        this.nomes = requireNonNull(nomes, "nomes");
        this.tipos = requireNonNull(tipos, "tipos");
        this.efeitos = new Efeitos(requireNonNull(programa, "programa"), nomes);
    }

    Simbolo simbolo(No no) {
        return this.nomes.simboloDe(no).orElseThrow(() -> faltando("símbolo", no));
    }

    Variavel declarar(No declaracao, Variavel.Especie especie) {
        Simbolo simbolo = this.simbolo(declaracao);
        Variavel variavel = new Variavel(simbolo.nome(), simbolo.tipo(), especie);
        this.variaveis.put(simbolo, variavel);
        this.simbolos.put(variavel, simbolo);
        return variavel;
    }

    Variavel variavel(No uso) {
        Variavel variavel = this.variaveis.get(this.simbolo(uso));
        if (variavel == null) {
            throw faltando("declaração", uso);
        }
        return variavel;
    }

    TipoSemantico tipo(Expressao expressao) {
        return this.tipos.tipoDe(expressao).orElseThrow(() -> faltando("tipo", expressao));
    }

    // O numeral leva o tipo com que foi calculado; os demais valores, o tipo da expressão.
    Optional<Imediato> constante(Expressao expressao) {
        return this.tipos.valorConstante(expressao).map(valor -> new Imediato(valor,
                valor instanceof ValorConstante.Inteiro inteiro ? inteiro.tipo() : this.tipo(expressao)));
    }

    // Se alguma chamada dentro de 'expressao' pode escrever na variável.
    boolean alteradaPor(Variavel variavel, Expressao expressao) {
        Simbolo simbolo = this.simbolos.get(variavel);
        return Percurso.nos(expressao).stream().anyMatch(no ->
                no instanceof Chamada chamada && this.efeitos.alteradosPor(chamada).contains(simbolo));
    }

    boolean indiceNaoConferido(AcessoVetor acesso) {
        return this.tipos.exigeVerificacaoDeLimites(acesso);
    }

    private static IllegalStateException faltando(String informacao, No no) {
        return new IllegalStateException("Sem " + informacao + " para o nó em " + no.posicao() + ": " + no);
    }
}
