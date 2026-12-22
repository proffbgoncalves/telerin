package br.edu.iff.telerin.semantica.escopo;

import static br.edu.iff.telerin.ast.Ast.num;
import static br.edu.iff.telerin.ast.Ast.tipo;
import static br.edu.iff.telerin.ast.Ast.var;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.ast.TipoSimples;
import br.edu.iff.telerin.semantica.simbolo.Simbolo;
import br.edu.iff.telerin.semantica.simbolo.Simbolo.Categoria;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import java.util.List;
import org.junit.jupiter.api.Test;

class EscopoTest {

    private static Simbolo variavel(String nome, TipoSemantico tipo) {
        return new Simbolo(nome, Categoria.VARIAVEL, tipo, var(tipo(TipoSimples.Base.INTEIRO), nome, num(0)));
    }

    @Test
    void declaraEResolveNoProprioEscopo() {
        Escopo global = Escopo.global();
        Simbolo x = variavel("x", TipoInteiro.CANAT);

        assertTrue(global.declarar(x));

        assertSame(x, global.local("x").orElseThrow());
        assertSame(x, global.resolver("x").orElseThrow());
    }

    @Test
    void nomeRepetidoNoMesmoEscopoNaoSobrescreve() {
        Escopo global = Escopo.global();
        Simbolo primeiro = variavel("x", TipoInteiro.CANAT);
        Simbolo segundo = variavel("x", Basico.REAL);

        assertTrue(global.declarar(primeiro));
        assertFalse(global.declarar(segundo));

        assertSame(primeiro, global.resolver("x").orElseThrow());
        assertEquals(1, global.simbolos().size());
    }

    @Test
    void resolveSubindoPelosPais() {
        Escopo global = Escopo.global();
        Escopo funcao = global.filho();
        Escopo bloco = funcao.filho();
        Simbolo g = variavel("g", TipoInteiro.CANAT);
        global.declarar(g);

        assertSame(g, bloco.resolver("g").orElseThrow());
        assertTrue(bloco.local("g").isEmpty());
        assertTrue(funcao.local("g").isEmpty());
    }

    @Test
    void localNaoSobe() {
        Escopo global = Escopo.global();
        Escopo filho = global.filho();
        global.declarar(variavel("g", TipoInteiro.CANAT));

        assertTrue(filho.local("g").isEmpty());
    }

    @Test
    void escoposIrmaosNaoSeEnxergam() {
        Escopo global = Escopo.global();
        Escopo primeiro = global.filho();
        Escopo segundo = global.filho();
        primeiro.declarar(variavel("a", TipoInteiro.CANAT));

        assertTrue(segundo.resolver("a").isEmpty());
        assertFalse(segundo.visivel("a"));
    }

    @Test
    void oMaisInternoVenceQuandoOBlocoRepeteONome() {
        Escopo global = Escopo.global();
        Escopo filho = global.filho();
        Simbolo deFora = variavel("x", TipoInteiro.CANAT);
        Simbolo deDentro = variavel("x", Basico.REAL);
        global.declarar(deFora);

        // O Escopo só guarda; a recusa do sombreamento é regra de quem declara (veja visivel).
        assertTrue(filho.declarar(deDentro));

        assertSame(deDentro, filho.resolver("x").orElseThrow());
        assertSame(deFora, global.resolver("x").orElseThrow());
    }

    @Test
    void visivelDetectaNomeNoEscopoAtualOuDeFora() {
        Escopo global = Escopo.global();
        Escopo bloco = global.filho().filho();
        global.declarar(variavel("limite", TipoInteiro.CANAT));
        bloco.declarar(variavel("i", TipoInteiro.CANAT));

        assertTrue(bloco.visivel("limite"));
        assertTrue(bloco.visivel("i"));
        assertFalse(bloco.visivel("outro"));
        assertFalse(global.visivel("i"));
    }

    @Test
    void simbolosVemNaOrdemDeDeclaracaoEImutaveis() {
        Escopo global = Escopo.global();
        Simbolo a = variavel("a", TipoInteiro.CANAT);
        Simbolo b = variavel("b", TipoInteiro.CANAT);
        Simbolo c = variavel("c", TipoInteiro.CANAT);
        global.declarar(c);
        global.declarar(a);
        global.declarar(b);

        List<Simbolo> lista = global.simbolos();

        assertEquals(List.of(c, a, b), lista);
        assertThrows(UnsupportedOperationException.class, () -> lista.add(a));
        // Mudar o escopo depois não altera uma lista já entregue.
        global.declarar(variavel("d", TipoInteiro.CANAT));
        assertEquals(3, lista.size());
    }

    @Test
    void globalNaoTemPaiEFilhoTem() {
        Escopo global = Escopo.global();
        Escopo filho = global.filho();

        assertTrue(global.pai().isEmpty());
        assertSame(global, filho.pai().orElseThrow());
    }

    @Test
    void rejeitaSimboloNulo() {
        assertThrows(NullPointerException.class, () -> Escopo.global().declarar(null));
    }
}
