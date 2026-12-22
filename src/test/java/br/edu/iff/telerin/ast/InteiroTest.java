package br.edu.iff.telerin.ast;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigInteger;
import org.junit.jupiter.api.Test;

class InteiroTest {

    private static BigInteger valor(String lexema) {
        return new Inteiro(Ast.P, lexema).valor();
    }

    @Test
    void leDecimalBinarioEHexadecimal() {
        assertEquals(BigInteger.ZERO, valor("0"));
        assertEquals(BigInteger.valueOf(255), valor("255"));
        assertEquals(BigInteger.valueOf(12), valor("0b1100"));
        assertEquals(BigInteger.valueOf(172), valor("0xAC"));
        assertEquals(BigInteger.valueOf(172), valor("0xac"));
    }

    @Test
    void guardaOLexemaIntacto() {
        assertEquals("0xAC", new Inteiro(Ast.P, "0xAC").lexema());
    }

    @Test
    void naoEstouraComNumeralMaiorQueInt() {
        BigInteger enorme = valor("99999999999999999999999");

        assertEquals(new BigInteger("99999999999999999999999"), enorme);
    }

    @Test
    void lexemaQueOLexerNuncaProduziriaFalhaNaConstrucao() {
        assertThrows(NumberFormatException.class, () -> new Inteiro(Ast.P, "abc"));
        assertThrows(NumberFormatException.class, () -> new Inteiro(Ast.P, "0b"));
    }

    @Test
    void literalInteiroTambemValidaOLexema() {
        assertEquals(BigInteger.TEN, new Literal(Ast.P, Literal.Categoria.INTEIRO, "10").valorInteiro());
        assertThrows(NumberFormatException.class,
                () -> new Literal(Ast.P, Literal.Categoria.INTEIRO, "1.5"));
    }

    @Test
    void literalNaoInteiroNaoTemValorInteiro() {
        Literal real = new Literal(Ast.P, Literal.Categoria.REAL, "1.5");

        assertThrows(IllegalStateException.class, real::valorInteiro);
    }
}
