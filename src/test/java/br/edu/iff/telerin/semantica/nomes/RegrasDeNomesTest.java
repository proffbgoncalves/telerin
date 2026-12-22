package br.edu.iff.telerin.semantica.nomes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.ast.Ast;
import br.edu.iff.telerin.semantica.Diagnostico;
import org.junit.jupiter.api.Test;

class RegrasDeNomesTest {

    @Test
    void nomeComecadoPorDoisSublinhadosEReservado() {
        assertTrue(RegrasDeNomes.reservado("__interno"));
        assertTrue(RegrasDeNomes.reservado("__"));
        assertTrue(RegrasDeNomes.reservado("___x"));
    }

    @Test
    void umSublinhadoOuSublinhadoNoMeioNaoReserva() {
        assertFalse(RegrasDeNomes.reservado("_x"));
        assertFalse(RegrasDeNomes.reservado("x__y"));
        assertFalse(RegrasDeNomes.reservado("x__"));
        assertFalse(RegrasDeNomes.reservado("valor"));
        assertFalse(RegrasDeNomes.reservado(""));
    }

    @Test
    void oDiagnosticoApontaParaONomeDeclarado() {
        // canat __interno = 1;   (o nome está na coluna 11)
        var nome = Ast.id(Ast.em(8, 11), "__interno");

        Diagnostico problema = RegrasDeNomes.verificar(nome).orElseThrow();

        assertEquals(Ast.em(8, 11), problema.posicao());
        assertEquals("Nome reservado: __interno", problema.mensagem());
    }

    @Test
    void nomeComumNaoGeraDiagnostico() {
        assertTrue(RegrasDeNomes.verificar(Ast.id("contador")).isEmpty());
    }
}
