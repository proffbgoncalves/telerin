package br.edu.iff.telerin.semantica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.Fonte;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.ast.Programa;
import br.edu.iff.telerin.ast.Variavel;
import br.edu.iff.telerin.semantica.constantes.ValorConstante;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipos.ResultadoTipos;
import java.math.BigInteger;
import java.util.Optional;
import org.junit.jupiter.api.Test;

// A representação consulta os tipos e as constantes pelo resultado da semântica, sem rodar de novo a
// passada de tipos.
class ResultadoSemanticoTest {

    private static Expressao inicializador(Programa programa) {
        return ((Variavel) programa.vola().itens().get(0)).inicializador().orElseThrow();
    }

    @Test
    void programaValidoTrazOsTiposEAsConstantes() {
        Programa programa = Fonte.ast("hauda cava { }", "minya cava { }",
                "vola cava { canat_min x = 1 + 2; }");
        ResultadoSemantico resultado = AnalisadorSemantico.analisar(programa);

        assertTrue(resultado.semErros());
        ResultadoTipos tipos = resultado.tipos().orElseThrow();
        Expressao soma = inicializador(programa);
        assertEquals(Optional.of(TipoInteiro.CANAT_MIN), tipos.tipoDe(soma));
        assertEquals(Optional.of(new ValorConstante.Inteiro(BigInteger.valueOf(3), TipoInteiro.CANAT_MIN)),
                tipos.valorConstante(soma));
    }

    @Test
    void erroDeNomeNaoTrazTipos() {
        Programa programa = Fonte.ast("hauda cava { }", "minya cava { }",
                "vola cava { canat x = y; }");
        ResultadoSemantico resultado = AnalisadorSemantico.analisar(programa);

        assertFalse(resultado.semErros());
        assertEquals(Optional.empty(), resultado.tipos());
    }

    @Test
    void erroDeTipoAindaTrazOsTiposParaOsDiagnosticos() {
        Programa programa = Fonte.ast("hauda cava { }", "minya cava { }",
                "vola cava { canat x = 1.5; }");
        ResultadoSemantico resultado = AnalisadorSemantico.analisar(programa);

        assertFalse(resultado.semErros());
        assertTrue(resultado.tipos().isPresent());
    }
}
