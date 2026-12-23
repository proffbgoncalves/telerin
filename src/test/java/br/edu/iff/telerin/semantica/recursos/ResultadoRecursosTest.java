package br.edu.iff.telerin.semantica.recursos;

import static br.edu.iff.telerin.ast.Ast.em;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.semantica.Diagnostico;
import java.util.List;
import org.junit.jupiter.api.Test;

class ResultadoRecursosTest {

    @Test
    void problemasSaemEmOrdemDePosicao() {
        Diagnostico tarde = new Diagnostico(em(9, 1), "b");
        Diagnostico cedo = new Diagnostico(em(2, 7), "a");
        Diagnostico mesmaLinhaDepois = new Diagnostico(em(2, 12), "c");

        ResultadoRecursos resultado = new ResultadoRecursos(List.of(tarde, mesmaLinhaDepois, cedo));

        assertEquals(List.of(cedo, mesmaLinhaDepois, tarde), resultado.problemas());
        assertFalse(resultado.semErros());
    }

    @Test
    void semProblemasSemErros() {
        assertTrue(new ResultadoRecursos(List.of()).semErros());
    }

    @Test
    void listaDeProblemasNaoPodeSerAlterada() {
        ResultadoRecursos resultado = new ResultadoRecursos(List.of(new Diagnostico(em(1, 1), "a")));

        assertThrows(UnsupportedOperationException.class, () -> resultado.problemas().clear());
    }
}
