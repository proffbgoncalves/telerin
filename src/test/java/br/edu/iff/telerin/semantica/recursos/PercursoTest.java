package br.edu.iff.telerin.semantica.recursos;

import static br.edu.iff.telerin.ast.Ast.bloco;
import static br.edu.iff.telerin.ast.Ast.nome;
import static br.edu.iff.telerin.ast.Ast.num;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.ast.AcessoVetor;
import br.edu.iff.telerin.ast.Ast;
import br.edu.iff.telerin.ast.Atribuicao;
import br.edu.iff.telerin.ast.Binaria;
import br.edu.iff.telerin.ast.Bloco;
import br.edu.iff.telerin.ast.Caso;
import br.edu.iff.telerin.ast.Chamada;
import br.edu.iff.telerin.ast.ComandoChamada;
import br.edu.iff.telerin.ast.Condicional;
import br.edu.iff.telerin.ast.Constante;
import br.edu.iff.telerin.ast.Contado;
import br.edu.iff.telerin.ast.Conversao;
import br.edu.iff.telerin.ast.Duracao;
import br.edu.iff.telerin.ast.Enquanto;
import br.edu.iff.telerin.ast.EscritaRecurso;
import br.edu.iff.telerin.ast.Espera;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.ast.Faca;
import br.edu.iff.telerin.ast.Impressao;
import br.edu.iff.telerin.ast.Inteiro;
import br.edu.iff.telerin.ast.ItemBloco;
import br.edu.iff.telerin.ast.Leitura;
import br.edu.iff.telerin.ast.ListaVetor;
import br.edu.iff.telerin.ast.No;
import br.edu.iff.telerin.ast.Nome;
import br.edu.iff.telerin.ast.OperacaoBits;
import br.edu.iff.telerin.ast.Para;
import br.edu.iff.telerin.ast.Programa;
import br.edu.iff.telerin.ast.Retorno;
import br.edu.iff.telerin.ast.Selecao;
import br.edu.iff.telerin.ast.TipoSimples.Base;
import br.edu.iff.telerin.ast.Unaria;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

// O percurso tem de alcançar todo filho de todo nó: é por ele que as regras de serial, de
// capacidade e de instante enxergam leituras e chamadas escondidas em qualquer canto.
class PercursoTest {

    private static List<String> nomes(List<No> nos) {
        return nos.stream().filter(Nome.class::isInstance).map(Nome.class::cast).map(Nome::texto).toList();
    }

    private static Impressao imprime(String marca) {
        return new Impressao(Ast.P, Impressao.Modo.IMPRIME, nome(marca));
    }

    @Test
    void devolvePaiAntesDosFilhosNaOrdemDoTexto() {
        Nome destino = nome("a");
        Binaria valor = Ast.soma(num(1), num(2));
        Atribuicao atribuicao = new Atribuicao(Ast.P, destino, valor);

        List<No> nos = Percurso.nos(atribuicao);

        assertEquals(5, nos.size());
        assertSame(atribuicao, nos.get(0));
        assertSame(destino, nos.get(1));
        assertSame(valor, nos.get(2));
        assertSame(valor.esquerda(), nos.get(3));
        assertSame(valor.direita(), nos.get(4));
    }

    // Um comando de cada tipo, com um nome de marca mN em cada posição de filho.
    private static Bloco umComandoDeCadaTipo() {
        AcessoVetor vetorAcessado = new AcessoVetor(Ast.P, nome("v"), nome("m5"));
        Bloco corpoDoCaso = bloco(imprime("m17"));
        List<ItemBloco> itens = List.of(
                Ast.var(Ast.tipo(Base.INTEIRO), "x", nome("m1")),
                new Constante(Ast.P, Ast.tipo(Base.INTEIRO), Ast.id("c"), nome("m2")),
                new Atribuicao(Ast.P, nome("m3"), nome("m4")),
                new Atribuicao(Ast.P, vetorAcessado, nome("m6")),
                new ComandoChamada(Ast.P, new Chamada(Ast.P, nome("f"), List.of(nome("m7"), nome("m8")))),
                imprime("m9"),
                new Espera(Ast.P, nome("m10")),
                new EscritaRecurso(Ast.P, EscritaRecurso.Modo.DIGITAL, nome("m11"), nome("r")),
                new Condicional(Ast.P, nome("m12"), Optional.of(Ast.id("h")), bloco(imprime("m13")),
                        Optional.of(bloco(imprime("m14")))),
                new Selecao(Ast.P, nome("m15"),
                        List.of(new Caso(Ast.P, nome("m16"), corpoDoCaso)), Optional.of(bloco(imprime("m18")))),
                new Enquanto(Ast.P, nome("m19"), bloco(imprime("m20"))),
                new Para(Ast.P, Optional.of(Ast.var(Ast.tipo(Base.INTEIRO), "i", nome("m21"))),
                        Optional.of(nome("m22")),
                        Optional.of(new ComandoChamada(Ast.P, new Chamada(Ast.P, nome("g"), List.of(nome("m23"))))),
                        bloco(imprime("m24"))),
                new Faca(Ast.P, bloco(imprime("m25")), nome("m26")),
                new Contado(Ast.P, nome("m27"), bloco(imprime("m28"))),
                new Retorno(Ast.P, Optional.of(nome("m29"))));
        return new Bloco(Ast.P, itens);
    }

    @Test
    void alcancaTodaPosicaoDeFilhoDeCadaComando() {
        List<String> esperado = List.of("m1", "m2", "m3", "m4", "v", "m5", "m6", "f", "m7", "m8", "m9", "m10",
                "m11", "r", "m12", "m13", "m14", "m15", "m16", "m17", "m18", "m19", "m20", "m21", "m22", "g",
                "m23", "m24", "m25", "m26", "m27", "m28", "m29");
        assertEquals(esperado, nomes(Percurso.nos(umComandoDeCadaTipo())));
    }

    @Test
    void alcancaTodaPosicaoDeFilhoDeCadaExpressao() {
        Expressao expressao = new Binaria(Ast.P, Binaria.Operador.SOMA, Ast.P,
                new Unaria(Ast.P, Unaria.Operador.MENOS, nome("a")),
                new Conversao(Ast.P, Ast.tipo(Base.INTEIRO), new OperacaoBits(Ast.P,
                        OperacaoBits.Operador.E_BIT, new Inteiro(Ast.P, "8"), nome("b"), Optional.of(nome("c")))));
        Expressao lista = new ListaVetor(Ast.P, List.of(nome("d"), new Leitura(Ast.P, Leitura.Tipo.ANALOGICA,
                Optional.of(nome("sensor"))), new Duracao(Ast.P, new Inteiro(Ast.P, "1"), new Inteiro(Ast.P, "2"))));

        assertEquals(List.of("a", "b", "c"), nomes(Percurso.nos(expressao)));
        assertEquals(List.of("d", "sensor"), nomes(Percurso.nos(lista)));
    }

    @Test
    void nenhumNoDeUmComandoDeCadaTipoApareceDuasVezes() {
        // Cada nó do corpo é um objeto próprio: se o percurso descesse duas vezes por um filho,
        // o mesmo objeto apareceria repetido e o conjunto por identidade ficaria menor que a lista.
        List<No> nos = Percurso.nos(umComandoDeCadaTipo());
        Set<No> distintos = Collections.newSetFromMap(new IdentityHashMap<>());
        distintos.addAll(nos);

        assertEquals(nos.size(), distintos.size());
        // e o bloco em si não entra: só os itens e o que há dentro deles
        assertTrue(nos.size() > 2 * 29, "lista curta demais: " + nos.size());
    }

    @Test
    void oPercursoNaoSaltaFilhoQuandoOMesmoObjetoApareceEmDoisLugares() {
        // O mesmo Nome usado como destino e como valor é visitado nas duas posições: o percurso
        // anda por posição, não por identidade (só as regras deduplicam, quando precisam).
        Nome repetido = nome("x");
        Atribuicao atribuicao = new Atribuicao(Ast.P, repetido, Ast.soma(repetido, num(1)));

        assertEquals(List.of("x", "x"), nomes(Percurso.nos(atribuicao)));
    }

    @Test
    void corposSaoOsDasFuncoesDepoisMinyaEVola() {
        Bloco corpoF = bloco();
        Bloco corpoG = bloco();
        Bloco minya = bloco();
        Bloco vola = bloco();
        Programa programa = Ast.programa(List.of(), List.of(), List.of(
                Ast.funcao(Ast.tipo(Base.VAZIO), "f", List.of(), corpoF),
                Ast.funcao(Ast.tipo(Base.VAZIO), "g", List.of(), corpoG)), minya, vola);

        List<Bloco> corpos = Percurso.corpos(programa);

        assertEquals(4, corpos.size());
        assertSame(corpoF, corpos.get(0));
        assertSame(corpoG, corpos.get(1));
        assertSame(minya, corpos.get(2));
        assertSame(vola, corpos.get(3));
    }
}
