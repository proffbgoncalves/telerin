package br.edu.iff.telerin.semantica.nomes;

import static br.edu.iff.telerin.ast.Ast.em;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.ast.Ast;
import br.edu.iff.telerin.ast.No;
import br.edu.iff.telerin.ast.Nome;
import br.edu.iff.telerin.ast.TipoSimples.Base;
import br.edu.iff.telerin.semantica.Diagnostico;
import br.edu.iff.telerin.semantica.simbolo.Simbolo;
import br.edu.iff.telerin.semantica.simbolo.Simbolo.Categoria;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ResultadoNomesTest {

    private static Simbolo simbolo(String nome, No declaracao) {
        return new Simbolo(nome, Categoria.VARIAVEL, TipoInteiro.CANAT, declaracao);
    }

    @Test
    void resultadoVazioNaoTemProblemas() {
        ResultadoNomes resultado = ResultadoNomes.vazio();

        assertTrue(resultado.semErrosDeNomes());
        assertTrue(resultado.problemas().isEmpty());
        assertTrue(resultado.simboloDe(Ast.nome("x")).isEmpty());
    }

    @Test
    void osTestesDasPassadasSeguintesMontamOResultadoAMao() {
        Nome uso = Ast.nome("x");
        Simbolo x = simbolo("x", Ast.var(Ast.tipo(Base.INTEIRO), "x", Ast.num(1)));

        ResultadoNomes resultado = new ResultadoNomes(Map.of(uso, x), List.of());

        assertSame(x, resultado.simboloDe(uso).orElseThrow());
        assertTrue(resultado.semErrosDeNomes());
    }

    @Test
    void comparaNosPorIdentidadeEMesmoSeForemIguaisPorConteudo() {
        // Dois usos de 'x' montados igualmente (mesmo texto e mesma posição) são nós diferentes.
        Nome primeiro = Ast.nome("x");
        Nome segundo = Ast.nome("x");
        assertEquals(primeiro, segundo);
        Simbolo a = simbolo("x", primeiro);
        Simbolo b = simbolo("x", segundo);
        Map<No, Simbolo> mapa = new IdentityHashMap<>();
        mapa.put(primeiro, a);
        mapa.put(segundo, b);

        ResultadoNomes resultado = new ResultadoNomes(mapa, List.of());

        assertEquals(2, resultado.vinculos().size());
        assertSame(a, resultado.simboloDe(primeiro).orElseThrow());
        assertSame(b, resultado.simboloDe(segundo).orElseThrow());
        assertNotSame(resultado.simboloDe(primeiro).orElseThrow(), resultado.simboloDe(segundo).orElseThrow());
    }

    @Test
    void guardaUmaCopiaDoMapaDeQuemCriou() {
        Nome uso = Ast.nome("x");
        Map<No, Simbolo> original = new HashMap<>();
        original.put(uso, simbolo("x", uso));

        ResultadoNomes resultado = new ResultadoNomes(original, List.of());
        original.clear();

        assertTrue(resultado.simboloDe(uso).isPresent());
        assertThrows(UnsupportedOperationException.class, () -> resultado.vinculos().clear());
    }

    @Test
    void problemasFicamEmOrdemDePosicaoEImutaveis() {
        List<Diagnostico> desordenados = new ArrayList<>(List.of(
                new Diagnostico(em(9, 1), "c"),
                new Diagnostico(em(2, 5), "a"),
                new Diagnostico(em(2, 9), "b")));

        ResultadoNomes resultado = new ResultadoNomes(Map.of(), desordenados);
        desordenados.clear();

        assertEquals(List.of("a", "b", "c"), resultado.problemas().stream().map(Diagnostico::mensagem).toList());
        assertFalse(resultado.semErrosDeNomes());
        assertThrows(UnsupportedOperationException.class, () -> resultado.problemas().clear());
    }
}
