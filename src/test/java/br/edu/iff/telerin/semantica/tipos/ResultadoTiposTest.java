package br.edu.iff.telerin.semantica.tipos;

import static br.edu.iff.telerin.ast.Ast.P;
import static br.edu.iff.telerin.ast.Ast.em;
import static br.edu.iff.telerin.ast.Ast.num;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.ast.AcessoVetor;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.ast.Literal;
import br.edu.iff.telerin.ast.Nome;
import br.edu.iff.telerin.semantica.Diagnostico;
import br.edu.iff.telerin.semantica.constantes.ValorConstante;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import br.edu.iff.telerin.semantica.tipo.Vetor;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

// O resultado é imutável, consulta por identidade e entrega os problemas em ordem; o Contexto
// é um valor simples que descarta ERRO.
class ResultadoTiposTest {

    private static final TipoInteiro CANAT = TipoInteiro.CANAT;

    @Test
    void naoEnxergaMudancasNasColecoesDeOrigem() {
        Literal literal = num(1);
        Map<Expressao, TipoSemantico> tipos = new IdentityHashMap<>();
        tipos.put(literal, CANAT);
        List<Diagnostico> problemas = new ArrayList<>();
        ResultadoTipos resultado = new ResultadoTipos(tipos, Map.of(), List.of(), problemas);

        tipos.clear();
        problemas.add(new Diagnostico(P, "depois"));

        assertEquals(Optional.of(CANAT), resultado.tipoDe(literal));
        assertTrue(resultado.semErros());
    }

    @Test
    void colecoesDevolvidasNaoSaoModificaveis() {
        Literal literal = num(1);
        ResultadoTipos resultado = new ResultadoTipos(Map.of(literal, CANAT), Map.of(), List.of(),
                List.of(new Diagnostico(P, "x")));

        assertThrows(UnsupportedOperationException.class, () -> resultado.tipos().clear());
        assertThrows(UnsupportedOperationException.class, () -> resultado.problemas().clear());
        assertThrows(UnsupportedOperationException.class, () -> resultado.limitesDinamicos().clear());
    }

    @Test
    void consultaPorIdentidadeEnaoPorConteudo() {
        Literal gravado = num(1);
        Literal igual = num(1);
        Map<Expressao, ValorConstante> valores = new HashMap<>();
        valores.put(gravado, new ValorConstante.Inteiro(BigInteger.ONE, CANAT));
        ResultadoTipos resultado = new ResultadoTipos(Map.of(gravado, CANAT), valores, List.of(), List.of());

        assertEquals(gravado, igual);
        assertTrue(resultado.tipoDe(gravado).isPresent());
        assertTrue(resultado.tipoDe(igual).isEmpty());
        assertTrue(resultado.valorConstante(gravado).isPresent());
        assertTrue(resultado.valorConstante(igual).isEmpty());
        assertEquals(Optional.of(BigInteger.ONE), resultado.constanteInteira(gravado));
    }

    @Test
    void limitesDinamicosTambemPorIdentidade() {
        AcessoVetor a = new AcessoVetor(P, new Nome(P, "v"), num(0));
        AcessoVetor igual = new AcessoVetor(P, new Nome(P, "v"), num(0));
        ResultadoTipos resultado = new ResultadoTipos(Map.of(), Map.of(), List.of(a), List.of());

        assertTrue(resultado.exigeVerificacaoDeLimites(a));
        assertFalse(resultado.exigeVerificacaoDeLimites(igual));
        assertEquals(1, resultado.limitesDinamicos().size());
    }

    @Test
    void problemasEmOrdemDePosicao() {
        ResultadoTipos resultado = new ResultadoTipos(Map.of(), Map.of(), List.of(), List.of(
                new Diagnostico(em(5, 1), "c"), new Diagnostico(em(1, 9), "b"), new Diagnostico(em(1, 2), "a")));

        assertEquals(List.of("a", "b", "c"), resultado.problemas().stream().map(Diagnostico::mensagem).toList());
        assertFalse(resultado.semErros());
    }

    @Test
    void recusaArgumentosNulos() {
        assertThrows(NullPointerException.class, () -> new ResultadoTipos(null, Map.of(), List.of(), List.of()));
        assertThrows(NullPointerException.class, () -> new ResultadoTipos(Map.of(), null, List.of(), List.of()));
        assertThrows(NullPointerException.class, () -> new ResultadoTipos(Map.of(), Map.of(), null, List.of()));
    }

    // ---- Contexto ----

    @Test
    void contextoComErroEquivaleASemContexto() {
        assertEquals(Contexto.SEM_CONTEXTO, Contexto.de(Basico.ERRO));
        assertTrue(Contexto.de(Basico.ERRO).esperado().isEmpty());
    }

    @Test
    void contextoSabeSeOTipoEInteiroOuVetor() {
        Vetor vetor = new Vetor(CANAT, 2);

        assertEquals(Optional.of(CANAT), Contexto.de(CANAT).inteiro());
        assertTrue(Contexto.de(CANAT).vetor().isEmpty());
        assertEquals(Optional.of(vetor), Contexto.de(vetor).vetor());
        assertTrue(Contexto.de(vetor).inteiro().isEmpty());
        assertTrue(Contexto.de(Basico.REAL).inteiro().isEmpty());
        assertTrue(Contexto.SEM_CONTEXTO.vetor().isEmpty());
    }

    @Test
    void contextoRecusaNulo() {
        assertThrows(NullPointerException.class, () -> new Contexto(null));
    }
}
