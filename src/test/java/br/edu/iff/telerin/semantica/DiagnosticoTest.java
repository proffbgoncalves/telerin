package br.edu.iff.telerin.semantica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import br.edu.iff.telerin.ast.Ast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class DiagnosticoTest {

    @Test
    void formataComoOsErrosDoLexicoEDoSintatico() {
        Diagnostico d = new Diagnostico(Ast.em(12, 7), "Não foi declarado: x");

        assertEquals("prog.tel:12:7: erro semântico: Não foi declarado: x", d.formatar("prog.tel"));
    }

    @Test
    void ordenaPorLinhaDepoisColunaDepoisMensagem() {
        Diagnostico tarde = new Diagnostico(Ast.em(9, 1), "c");
        Diagnostico meio = new Diagnostico(Ast.em(3, 8), "b");
        Diagnostico cedo = new Diagnostico(Ast.em(3, 2), "z");
        Diagnostico empateA = new Diagnostico(Ast.em(3, 8), "a");
        List<Diagnostico> lista = new ArrayList<>(List.of(tarde, meio, cedo, empateA));

        Collections.sort(lista);

        assertEquals(List.of(cedo, empateA, meio, tarde), lista);
    }

    @Test
    void rejeitaCampoNulo() {
        assertThrows(NullPointerException.class, () -> new Diagnostico(null, "x"));
        assertThrows(NullPointerException.class, () -> new Diagnostico(Ast.P, null));
    }
}
