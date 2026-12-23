package br.edu.iff.telerin.geracao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.Fonte;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class NomesTest {

    private static Nomes globais(String... nomes) {
        return new Nomes(Fonte.ri("hauda cava { }",
                Stream.of(nomes).map(nome -> "canat " + nome + " = 1;").collect(Collectors.joining(" ")),
                "minya cava { }  vola cava { }"));
    }

    @Test
    void nomeQueServeEmCppNaoMuda() {
        Nomes nomes = globais("led", "LIMITE", "x", "calma_1", "valor");
        for (String nome : List.of("led", "LIMITE", "x", "calma_1", "valor")) {
            assertEquals(nome, nomes.de(nome));
        }
    }

    @Test
    void acentosELetrasDeForaDoAsciiSaoTrocados() {
        Nomes nomes = globais("ação", "þarma", "π", "_oculto", "a__b");
        assertEquals("acao", nomes.de("ação"));
        assertEquals("tharma", nomes.de("þarma"));
        assertEquals("u3c0", nomes.de("π"));
        assertEquals("n_oculto", nomes.de("_oculto"));
        assertEquals("a_b", nomes.de("a__b"));
    }

    @Test
    void nomeDecompostoEOMesmoNome() {
        assertEquals("cafe", globais("café").de("cafe\u0301"));
    }

    @Test
    void palavrasDeCppEDoArduinoSaoDesviadas() {
        Nomes nomes = globais("while", "delay", "HIGH", "min", "setup", "B1", "PORTA", "index", "y1", "Serial");
        for (String nome : List.of("while", "delay", "HIGH", "min", "setup", "B1", "PORTA", "index", "y1", "Serial")) {
            assertEquals(nome + "_1", nomes.de(nome));
        }
    }

    @Test
    void prefixoDoGeradorFicaReservado() {
        Nomes nomes = globais("tel_soma", "TEL_I_RANGE", "tel_t1");
        assertEquals("n_tel_soma", nomes.de("tel_soma"));
        assertEquals("n_TEL_I_RANGE", nomes.de("TEL_I_RANGE"));
        assertEquals("n_tel_t1", nomes.de("tel_t1"));
    }

    @Test
    void nomesDiferentesNuncaColidem() {
        // 'acao' já serve e fica como está, mesmo declarado por último
        List<String> origem = List.of("ação", "açao", "acão", "acao_1", "delay", "delay_1", "acao");
        Nomes nomes = globais(origem.toArray(String[]::new));
        assertEquals("acao", nomes.de("acao"));
        assertEquals("delay_1", nomes.de("delay_1"));
        List<String> cpp = origem.stream().map(nomes::de).toList();
        assertEquals(origem.size(), new HashSet<>(cpp).size(), cpp.toString());
        assertTrue(cpp.stream().allMatch(nome -> nome.matches("[A-Za-z][A-Za-z0-9_]*")), cpp.toString());
    }

    @Test
    void locaisParametrosEFuncoesTambemEntram() {
        Nomes nomes = new Nomes(Fonte.ri("hauda cava { leper_car saída = leper(13) : dammë; }",
                "car canat função(canat número) cava { né_cava né cava { canat índice = 1; auta índice; } auta número; }",
                "minya cava { minya_lambë 9600; }  vola cava { né_cava mapa han bits cava { } }"));
        assertEquals("saida", nomes.de("saída"));
        assertEquals("funcao", nomes.de("função"));
        assertEquals("numero", nomes.de("número"));
        assertEquals("indice", nomes.de("índice"));
        assertEquals("bits", nomes.de("bits"));
    }
}
