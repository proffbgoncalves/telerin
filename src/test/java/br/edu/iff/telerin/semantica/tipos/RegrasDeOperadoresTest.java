package br.edu.iff.telerin.semantica.tipos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.ast.Binaria.Operador;
import br.edu.iff.telerin.ast.Unaria;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.Capacidade;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipo.TipoRecurso;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import br.edu.iff.telerin.semantica.tipo.Vetor;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

// A tabela de operadores inteira, sem AST: quem combina com quem e o que resulta.
class RegrasDeOperadoresTest {

    private static final TipoInteiro CANAT = TipoInteiro.CANAT;
    private static final TipoInteiro CANAT_MIN = TipoInteiro.CANAT_MIN;

    private static final List<Operador> ARITMETICOS = List.of(Operador.SOMA, Operador.SUBTRACAO,
            Operador.MULTIPLICACAO, Operador.DIVISAO, Operador.RESTO);
    private static final List<Operador> ORDEM = List.of(Operador.MENOR, Operador.MENOR_IGUAL, Operador.MAIOR,
            Operador.MAIOR_IGUAL);
    private static final List<Operador> IGUALDADE = List.of(Operador.IGUAL, Operador.DIFERENTE);
    private static final List<Operador> LOGICOS = List.of(Operador.E, Operador.OU);

    private static Optional<TipoSemantico> binaria(Operador operador, TipoSemantico a, TipoSemantico b) {
        return RegrasDeOperadores.binaria(operador, a, b);
    }

    @Test
    void inteirosAceitamAsCincoOperacoesEDaoOMesmoTipo() {
        for (TipoInteiro tipo : List.of(CANAT, CANAT_MIN, new TipoInteiro(true, 8), new TipoInteiro(false, 32))) {
            for (Operador operador : ARITMETICOS) {
                assertEquals(Optional.of(tipo), binaria(operador, tipo, tipo), operador + " em " + tipo);
            }
        }
    }

    @Test
    void duineAceitaTudoMenosResto() {
        for (Operador operador : ARITMETICOS) {
            Optional<TipoSemantico> esperado = operador == Operador.RESTO
                    ? Optional.empty()
                    : Optional.of(Basico.REAL);
            assertEquals(esperado, binaria(operador, Basico.REAL, Basico.REAL), operador.toString());
        }
    }

    @Test
    void duracaoSoSomaESubtrai() {
        assertEquals(Optional.of(Basico.DURACAO), binaria(Operador.SOMA, Basico.DURACAO, Basico.DURACAO));
        assertEquals(Optional.of(Basico.DURACAO), binaria(Operador.SUBTRACAO, Basico.DURACAO, Basico.DURACAO));
        for (Operador operador : List.of(Operador.MULTIPLICACAO, Operador.DIVISAO, Operador.RESTO)) {
            assertTrue(binaria(operador, Basico.DURACAO, Basico.DURACAO).isEmpty(), operador.toString());
        }
    }

    @Test
    void instanteSoSubtraiOutroInstanteEDaDuracao() {
        assertEquals(Optional.of(Basico.DURACAO), binaria(Operador.SUBTRACAO, Basico.INSTANTE, Basico.INSTANTE));
        for (Operador operador : List.of(Operador.SOMA, Operador.MULTIPLICACAO, Operador.DIVISAO, Operador.RESTO,
                Operador.MENOR, Operador.IGUAL, Operador.DIFERENTE)) {
            assertTrue(binaria(operador, Basico.INSTANTE, Basico.INSTANTE).isEmpty(), operador.toString());
        }
        assertTrue(binaria(Operador.SOMA, Basico.INSTANTE, Basico.DURACAO).isEmpty());
        assertTrue(binaria(Operador.SUBTRACAO, Basico.INSTANTE, Basico.DURACAO).isEmpty());
        assertTrue(binaria(Operador.SUBTRACAO, Basico.DURACAO, Basico.INSTANTE).isEmpty());
    }

    @Test
    void ordemParaInteirosDuineEDuracao() {
        for (Operador operador : ORDEM) {
            for (TipoSemantico tipo : List.of(CANAT, CANAT_MIN, Basico.REAL, Basico.DURACAO)) {
                assertEquals(Optional.of(Basico.LOGICO), binaria(operador, tipo, tipo), operador + " em " + tipo);
            }
            for (TipoSemantico tipo : List.of(Basico.LOGICO, Basico.NIVEL, Basico.TEXTO, Basico.OPCIONAL,
                    Basico.INSTANTE)) {
                assertTrue(binaria(operador, tipo, tipo).isEmpty(), operador + " em " + tipo);
            }
        }
    }

    @Test
    void igualdadeAceitaAindaLogicosENiveis() {
        for (Operador operador : IGUALDADE) {
            for (TipoSemantico tipo : List.of(CANAT, Basico.REAL, Basico.DURACAO, Basico.LOGICO, Basico.NIVEL)) {
                assertEquals(Optional.of(Basico.LOGICO), binaria(operador, tipo, tipo), operador + " em " + tipo);
            }
            for (TipoSemantico tipo : List.of(Basico.TEXTO, Basico.OPCIONAL, Basico.INSTANTE, Basico.VAZIO,
                    new Vetor(CANAT, 2), new TipoRecurso(Capacidade.SAIDA_DIGITAL))) {
                assertTrue(binaria(operador, tipo, tipo).isEmpty(), operador + " em " + tipo);
            }
        }
    }

    @Test
    void yeEHecoYeSoParaLogicos() {
        for (Operador operador : LOGICOS) {
            assertEquals(Optional.of(Basico.LOGICO), binaria(operador, Basico.LOGICO, Basico.LOGICO));
            assertTrue(binaria(operador, CANAT, CANAT).isEmpty());
            assertTrue(binaria(operador, Basico.NIVEL, Basico.NIVEL).isEmpty());
        }
    }

    @Test
    void tiposDiferentesNuncaCombinamEmNenhumOperador() {
        List<TipoSemantico> tipos = List.of(CANAT, CANAT_MIN, new TipoInteiro(true, 16), Basico.REAL,
                Basico.LOGICO, Basico.NIVEL, Basico.DURACAO, Basico.TEXTO);
        for (Operador operador : Operador.values()) {
            for (TipoSemantico a : tipos) {
                for (TipoSemantico b : tipos) {
                    if (!a.equals(b)) {
                        assertTrue(binaria(operador, a, b).isEmpty(), operador + " em " + a + " e " + b);
                    }
                }
            }
        }
    }

    @Test
    void unarias() {
        assertEquals(Optional.of(CANAT), RegrasDeOperadores.unaria(Unaria.Operador.MENOS, CANAT));
        assertEquals(Optional.of(CANAT_MIN), RegrasDeOperadores.unaria(Unaria.Operador.MENOS, CANAT_MIN));
        assertEquals(Optional.of(Basico.REAL), RegrasDeOperadores.unaria(Unaria.Operador.MENOS, Basico.REAL));
        assertEquals(Optional.of(Basico.LOGICO),
                RegrasDeOperadores.unaria(Unaria.Operador.NEGACAO_LOGICA, Basico.LOGICO));
        for (TipoSemantico tipo : List.of(Basico.LOGICO, Basico.NIVEL, Basico.DURACAO, Basico.INSTANTE, Basico.TEXTO)) {
            assertTrue(RegrasDeOperadores.unaria(Unaria.Operador.MENOS, tipo).isEmpty(), tipo.toString());
        }
        for (TipoSemantico tipo : List.of(CANAT, Basico.REAL, Basico.NIVEL)) {
            assertTrue(RegrasDeOperadores.unaria(Unaria.Operador.NEGACAO_LOGICA, tipo).isEmpty(), tipo.toString());
        }
    }
}
