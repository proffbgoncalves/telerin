package br.edu.iff.telerin.semantica.tipo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;
import org.junit.jupiter.api.Test;

class TiposTest {

    @Test
    void escreveOsTiposComoOProgramadorOsEscreve() {
        assertEquals("canat", TipoInteiro.CANAT.toString());
        assertEquals("canat<8>", new TipoInteiro(true, 8).toString());
        assertEquals("canat<16>", new TipoInteiro(true, 16).toString());
        assertEquals("canat_min", TipoInteiro.CANAT_MIN.toString());
        assertEquals("canat_min<16>", new TipoInteiro(false, 16).toString());
        assertEquals("canat_min<32>", new TipoInteiro(false, 32).toString());
        assertEquals("duinë", Basico.REAL.toString());
        assertEquals("né_lambë", Basico.LOGICO.toString());
        assertEquals("duimë_dammë", Basico.NIVEL.toString());
        assertEquals("lúmë", Basico.DURACAO.toString());
        assertEquals("lúmë<lúmë_min>", Basico.INSTANTE.toString());
        assertEquals("lambë", Basico.TEXTO.toString());
        assertEquals("mapa_min", Basico.OPCIONAL.toString());
        assertEquals("aba_car", Basico.VAZIO.toString());
        assertEquals("[canat_min; 3]", new Vetor(TipoInteiro.CANAT_MIN, 3).toString());
        assertEquals("[duinë; 256]", new Vetor(Basico.REAL, 256).toString());
        assertEquals("leper_car", new TipoRecurso(Capacidade.SAIDA_DIGITAL).toString());
        assertEquals("duinë_car", new TipoRecurso(Capacidade.SAIDA_PWM).toString());
    }

    @Test
    void erroEDistinguivelDeQualquerOutroTipo() {
        assertTrue(Basico.ERRO.erro());
        for (Basico basico : Basico.values()) {
            if (basico != Basico.ERRO) {
                assertFalse(basico.erro(), basico.name());
            }
        }
        assertFalse(TipoInteiro.CANAT.erro());
        assertFalse(new Vetor(Basico.ERRO, 2).erro());
        assertFalse(new TipoRecurso(Capacidade.SAIDA_PWM).erro());
    }

    @Test
    void tiposIguaisPorValorEDiferentesNaLarguraOuNoSinal() {
        assertEquals(TipoInteiro.CANAT, new TipoInteiro(true, 32));
        assertEquals(new Vetor(Basico.REAL, 4), new Vetor(Basico.REAL, 4));
        assertNotEquals(new Vetor(Basico.REAL, 4), new Vetor(Basico.REAL, 5));
        assertNotEquals(new TipoInteiro(true, 8), new TipoInteiro(false, 8));
        assertNotEquals(new TipoInteiro(true, 8), new TipoInteiro(true, 16));
        assertNotEquals(new TipoRecurso(Capacidade.ENTRADA_DIGITAL), new TipoRecurso(Capacidade.ENTRADA_PULLUP));
        assertNotEquals(TipoInteiro.CANAT, Basico.NUMERAL);
    }

    @Test
    void soAceitaLarguras8_16e32() {
        for (int largura : new int[] {8, 16, 32}) {
            new TipoInteiro(true, largura);
            new TipoInteiro(false, largura);
        }
        for (int invalida : new int[] {0, 7, 24, 64, -8}) {
            assertThrows(IllegalArgumentException.class, () -> new TipoInteiro(true, invalida));
        }
        assertTrue(TipoInteiro.larguraValida(16));
        assertFalse(TipoInteiro.larguraValida(7));
        assertFalse(TipoInteiro.larguraValida(1L << 40));
    }

    @Test
    void faixaDosInteirosSegueASecao22_3() {
        assertEquals(BigInteger.valueOf(-128), new TipoInteiro(true, 8).minimo());
        assertEquals(BigInteger.valueOf(127), new TipoInteiro(true, 8).maximo());
        assertEquals(BigInteger.valueOf(-32768), new TipoInteiro(true, 16).minimo());
        assertEquals(BigInteger.valueOf(32767), new TipoInteiro(true, 16).maximo());
        assertEquals(BigInteger.valueOf(Integer.MIN_VALUE), TipoInteiro.CANAT.minimo());
        assertEquals(BigInteger.valueOf(Integer.MAX_VALUE), TipoInteiro.CANAT.maximo());
        assertEquals(BigInteger.ZERO, TipoInteiro.CANAT_MIN.minimo());
        assertEquals(BigInteger.valueOf(255), TipoInteiro.CANAT_MIN.maximo());
        assertEquals(BigInteger.valueOf(65535), new TipoInteiro(false, 16).maximo());
        assertEquals(BigInteger.valueOf(4294967295L), new TipoInteiro(false, 32).maximo());
    }

    @Test
    void cabeConfereOsDoisLimites() {
        assertTrue(TipoInteiro.CANAT_MIN.cabe(BigInteger.valueOf(255)));
        assertFalse(TipoInteiro.CANAT_MIN.cabe(BigInteger.valueOf(256)));
        assertFalse(TipoInteiro.CANAT_MIN.cabe(BigInteger.valueOf(-1)));
        assertTrue(new TipoInteiro(true, 8).cabe(BigInteger.valueOf(-128)));
        assertFalse(new TipoInteiro(true, 8).cabe(BigInteger.valueOf(-129)));
        assertFalse(TipoInteiro.CANAT.cabe(new BigInteger("99999999999999999999")));
    }

    @Test
    void vetorTemDe1a256Elementos() {
        new Vetor(Basico.REAL, 1);
        new Vetor(Basico.REAL, Vetor.TAMANHO_MAXIMO);
        assertThrows(IllegalArgumentException.class, () -> new Vetor(Basico.REAL, 0));
        assertThrows(IllegalArgumentException.class, () -> new Vetor(Basico.REAL, 257));
        assertThrows(NullPointerException.class, () -> new Vetor(null, 3));
    }

    @Test
    void ostiposSaoUmaHierarquiaSelada() {
        TipoSemantico[] todos = {Basico.REAL, TipoInteiro.CANAT, new Vetor(Basico.REAL, 2),
            new TipoRecurso(Capacidade.SAIDA_PWM)};

        for (TipoSemantico tipo : todos) {
            // Sem 'default': deixa de compilar se surgir um tipo novo sem tratamento aqui.
            String familia = switch (tipo) {
                case Basico b -> "basico";
                case TipoInteiro i -> "inteiro";
                case Vetor v -> "vetor";
                case TipoRecurso r -> "recurso";
            };
            assertFalse(familia.isEmpty());
        }
    }
}
