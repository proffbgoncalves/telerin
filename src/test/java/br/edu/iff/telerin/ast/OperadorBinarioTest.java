package br.edu.iff.telerin.ast;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class OperadorBinarioTest {

    @Test
    void todoOperadorPertenceAExatamenteUmaFamilia() {
        for (Binaria.Operador operador : Binaria.Operador.values()) {
            long familias = Arrays.asList(operador.aritmetico(), operador.ordem(),
                    operador.igualdade(), operador.logico()).stream().filter(Boolean::booleanValue).count();
            assertEquals(1, familias, operador.lexema());
        }
    }

    @Test
    void ordemNaoIncluiIgualdadeMasRelacionalInclui() {
        assertTrue(Binaria.Operador.MENOR.ordem());
        assertTrue(Binaria.Operador.MAIOR_IGUAL.ordem());
        assertFalse(Binaria.Operador.IGUAL.ordem());
        assertFalse(Binaria.Operador.DIFERENTE.ordem());
        assertTrue(Binaria.Operador.IGUAL.relacional());
        assertTrue(Binaria.Operador.DIFERENTE.relacional());
    }

    @Test
    void ordemPrecisaDeOperandosOrdenaveisEIgualdadeNao() {
        assertEquals(4, Arrays.stream(Binaria.Operador.values()).filter(Binaria.Operador::ordem).count());
        assertEquals(2, Arrays.stream(Binaria.Operador.values()).filter(Binaria.Operador::igualdade).count());
    }
}
