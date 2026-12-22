package br.edu.iff.telerin.semantica.simbolo;

import static br.edu.iff.telerin.ast.Ast.constante;
import static br.edu.iff.telerin.ast.Ast.num;
import static br.edu.iff.telerin.ast.Ast.tipo;
import static br.edu.iff.telerin.ast.Ast.var;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.ast.No;
import br.edu.iff.telerin.ast.TipoSimples;
import br.edu.iff.telerin.semantica.simbolo.Simbolo.Categoria;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.Capacidade;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipo.TipoRecurso;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class SimboloTest {

    private static final No DECLARACAO = var(tipo(TipoSimples.Base.INTEIRO), "x", num(1));

    private static Simbolo simbolo(String nome, Categoria categoria, TipoSemantico tipo) {
        return new Simbolo(nome, categoria, tipo, DECLARACAO);
    }

    @Test
    void soVariavelEParametroDeDadosSaoGravaveis() {
        assertTrue(simbolo("v", Categoria.VARIAVEL, TipoInteiro.CANAT).gravavel());
        assertTrue(simbolo("p", Categoria.PARAMETRO, TipoInteiro.CANAT).gravavel());
        assertFalse(simbolo("c", Categoria.CONSTANTE, TipoInteiro.CANAT).gravavel());
        assertFalse(simbolo("led", Categoria.RECURSO, new TipoRecurso(Capacidade.SAIDA_DIGITAL)).gravavel());
        assertFalse(simbolo("r", Categoria.PARAMETRO_RECURSO, new TipoRecurso(Capacidade.SAIDA_DIGITAL)).gravavel());
        assertFalse(simbolo("f", Categoria.FUNCAO, TipoInteiro.CANAT).gravavel());
    }

    @Test
    void soFuncaoEProcedimentoSaoChamaveis() {
        assertTrue(simbolo("f", Categoria.FUNCAO, TipoInteiro.CANAT).chamavel());
        assertTrue(simbolo("p", Categoria.PROCEDIMENTO, Basico.VAZIO).chamavel());
        assertFalse(simbolo("v", Categoria.VARIAVEL, TipoInteiro.CANAT).chamavel());
        assertFalse(simbolo("led", Categoria.RECURSO, new TipoRecurso(Capacidade.SAIDA_PWM)).chamavel());
    }

    @Test
    void soVariavelConstanteEParametroSaoValores() {
        assertTrue(simbolo("v", Categoria.VARIAVEL, TipoInteiro.CANAT).valor());
        assertTrue(simbolo("c", Categoria.CONSTANTE, TipoInteiro.CANAT).valor());
        assertTrue(simbolo("p", Categoria.PARAMETRO, TipoInteiro.CANAT).valor());
        assertFalse(simbolo("f", Categoria.FUNCAO, TipoInteiro.CANAT).valor());
        assertFalse(simbolo("p", Categoria.PROCEDIMENTO, Basico.VAZIO).valor());
        assertFalse(simbolo("led", Categoria.RECURSO, new TipoRecurso(Capacidade.SAIDA_DIGITAL)).valor());
    }

    @Test
    void recursoEParametroDeCapacidadeSaoRecursos() {
        assertTrue(simbolo("led", Categoria.RECURSO, new TipoRecurso(Capacidade.SAIDA_DIGITAL)).recurso());
        assertTrue(simbolo("r", Categoria.PARAMETRO_RECURSO, new TipoRecurso(Capacidade.SAIDA_DIGITAL)).recurso());
        assertFalse(simbolo("v", Categoria.VARIAVEL, TipoInteiro.CANAT).recurso());
    }

    @Test
    void gravavelChamavelERecursoSaoExclusivos() {
        // Nenhuma categoria é, ao mesmo tempo, gravável, chamável e recurso.
        for (Categoria categoria : Categoria.values()) {
            Simbolo s = simbolo("x", categoria, Basico.ERRO);
            int respostas = (s.gravavel() ? 1 : 0) + (s.chamavel() ? 1 : 0) + (s.recurso() ? 1 : 0);
            assertTrue(respostas <= 1, categoria.name());
        }
    }

    @Test
    void parametrosSaoCopiadosEImutaveis() {
        Simbolo n = simbolo("n", Categoria.PARAMETRO, TipoInteiro.CANAT);
        List<Simbolo> lista = new ArrayList<>(List.of(n));
        Simbolo funcao = new Simbolo("f", Categoria.FUNCAO, TipoInteiro.CANAT, lista, DECLARACAO);

        lista.clear();

        assertEquals(1, funcao.parametros().size());
        assertSame(n, funcao.parametros().get(0));
        assertThrows(UnsupportedOperationException.class, () -> funcao.parametros().add(n));
    }

    @Test
    void soFuncaoEProcedimentoTemParametros() {
        Simbolo n = simbolo("n", Categoria.PARAMETRO, TipoInteiro.CANAT);

        assertThrows(IllegalArgumentException.class,
                () -> new Simbolo("v", Categoria.VARIAVEL, TipoInteiro.CANAT, List.of(n), DECLARACAO));
        new Simbolo("p", Categoria.PROCEDIMENTO, Basico.VAZIO, List.of(n), DECLARACAO);
    }

    @Test
    void doisSimbolosSoSaoOMesmoSeForemOMesmoObjeto() {
        // Duas declarações montadas à mão e iguais por conteúdo continuam símbolos distintos.
        No a = constante(tipo(TipoSimples.Base.INTEIRO), "c", num(1));
        No b = constante(tipo(TipoSimples.Base.INTEIRO), "c", num(1));
        assertEquals(a, b);

        Simbolo primeiro = new Simbolo("c", Categoria.CONSTANTE, TipoInteiro.CANAT, a);
        Simbolo segundo = new Simbolo("c", Categoria.CONSTANTE, TipoInteiro.CANAT, b);

        assertNotEquals(primeiro, segundo);
        assertEquals(primeiro, primeiro);
        assertEquals(primeiro.hashCode(), primeiro.hashCode());
    }

    @Test
    void rejeitaCampoNulo() {
        assertThrows(NullPointerException.class,
                () -> new Simbolo(null, Categoria.VARIAVEL, TipoInteiro.CANAT, DECLARACAO));
        assertThrows(NullPointerException.class,
                () -> new Simbolo("x", Categoria.VARIAVEL, null, DECLARACAO));
        assertThrows(NullPointerException.class,
                () -> new Simbolo("x", Categoria.VARIAVEL, TipoInteiro.CANAT, null));
    }

    @Test
    void descreveOSimbolo() {
        assertEquals("VARIAVEL x: canat_min<16>",
                simbolo("x", Categoria.VARIAVEL, new TipoInteiro(false, 16)).toString());
    }
}
