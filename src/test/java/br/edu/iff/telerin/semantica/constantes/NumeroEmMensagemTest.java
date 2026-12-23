package br.edu.iff.telerin.semantica.constantes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigInteger;
import org.junit.jupiter.api.Test;

class NumeroEmMensagemTest {

    @Test
    void numeroAteOLimiteApareceInteiro() {
        String quarenta = "9".repeat(NumeroEmMensagem.LIMITE);

        assertEquals(quarenta, NumeroEmMensagem.de(new BigInteger(quarenta)));
        assertEquals("-" + quarenta, NumeroEmMensagem.de(new BigInteger("-" + quarenta)));
        assertEquals("0", NumeroEmMensagem.de(BigInteger.ZERO));
        assertEquals("256", NumeroEmMensagem.de(BigInteger.valueOf(256)));
    }

    @Test
    void numeroAcimaDoLimiteMostraOInicioEAQuantidadeDeDigitos() {
        String quarentaEUm = "1" + "0".repeat(NumeroEmMensagem.LIMITE);

        assertEquals("10000000000000000000…(41 dígitos)", NumeroEmMensagem.de(new BigInteger(quarentaEUm)));
        assertEquals("-10000000000000000000…(41 dígitos)", NumeroEmMensagem.de(new BigInteger("-" + quarentaEUm)));
    }

    @Test
    void lexemaAteOLimiteApareceInteiroEAcimaFicaAbreviado() {
        assertEquals("1e39", NumeroEmMensagem.de("1e39"));
        assertEquals("a".repeat(40), NumeroEmMensagem.de("a".repeat(40)));
        assertEquals("aaaaaaaaaaaaaaaaaaaa…(41 caracteres)", NumeroEmMensagem.de("a".repeat(41)));
    }

    @Test
    void recusaNulo() {
        assertThrows(NullPointerException.class, () -> NumeroEmMensagem.de((BigInteger) null));
        assertThrows(NullPointerException.class, () -> NumeroEmMensagem.de((String) null));
    }
}
