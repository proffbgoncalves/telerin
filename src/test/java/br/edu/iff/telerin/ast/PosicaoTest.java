package br.edu.iff.telerin.ast;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class PosicaoTest {

    @Test
    void aceitaLinhaEColunaAPartirDeUm() {
        Posicao posicao = new Posicao(1, 1);

        assertEquals(1, posicao.linha());
        assertEquals(1, posicao.coluna());
    }

    @Test
    void rejeitaColunaZeroParaNaoEsquecerDeSomarUmAoAntlr() {
        assertThrows(IllegalArgumentException.class, () -> new Posicao(3, 0));
    }

    @Test
    void rejeitaLinhaZeroOuNegativa() {
        assertThrows(IllegalArgumentException.class, () -> new Posicao(0, 5));
        assertThrows(IllegalArgumentException.class, () -> new Posicao(-1, 5));
    }

    @Test
    void imprimeNoFormatoDosDiagnosticos() {
        assertEquals("12:7", new Posicao(12, 7).toString());
    }
}
