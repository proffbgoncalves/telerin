package br.edu.iff.telerin.semantica.fluxo;

import static org.junit.jupiter.api.Assertions.assertEquals;

import br.edu.iff.telerin.Fonte;
import br.edu.iff.telerin.ast.Programa;
import br.edu.iff.telerin.semantica.nomes.ResolvedorCorpos;
import br.edu.iff.telerin.semantica.nomes.ResultadoNomes;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class VerificadorFluxoTest {

    private static List<String> problemas(String funcoes, String vola) {
        Programa programa = Fonte.ast("hauda cava {}", funcoes, "minya cava {}", "vola cava {", vola, "}");
        ResultadoNomes nomes = ResolvedorCorpos.resolver(programa);
        assertEquals(List.of(), nomes.problemas());
        return VerificadorFluxo.verificar(programa, nomes).stream()
                .map(problema -> problema.posicao() + " " + problema.mensagem()).toList();
    }

    private static List<String> emVola(String corpo) {
        return problemas("", corpo);
    }

    private static List<String> funcao(String corpo) {
        return problemas("car canat f(canat x) cava { " + corpo + " }", "");
    }

    private static final List<String> SEM_RETORNO = List.of("2:11 Nem todos os caminhos retornam: f");

    // ---- laços ----

    @Test
    void lancaEVolaMinyaForaDeLaco() {
        assertEquals(List.of("5:1 lanca fora de laço"), emVola("lanca;"));
        assertEquals(List.of("5:1 vola_minya fora de laço"), emVola("vola_minya;"));
        assertEquals(List.of("5:19 lanca fora de laço"), emVola("né_cava né cava { lanca; }"));
        assertEquals(List.of("5:32 lanca fora de laço"), emVola("né_cava né cava {} heco cava { lanca; }"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"vola_né né cava { %s }", "vola_delia (;;) cava { %s }", "vola_canat 2 cava { %s }",
        "vola_car cava { %s } vola_né né;", "vola_né né cava { car_heco 1 cava { car_min 1 cava { %s } } }",
        "vola_né né cava { né_cava né cava {} heco cava { %s } }"})
    void dentroDeCadaLacoSaoPermitidos(String laco) {
        assertEquals(List.of(), emVola(laco.formatted("lanca;")));
        assertEquals(List.of(), emVola(laco.formatted("vola_minya;")));
    }

    @Test
    void selecaoNaoELacoENoPadraoTambemNao() {
        assertEquals(List.of("5:36 lanca fora de laço"),
                emVola("car_heco 1 cava { car_min 1 cava { lanca; } }"));
        assertEquals(1, emVola("car_heco 1 cava { car_min 1 cava {} heco cava { lanca; } }").size());
    }

    @Test
    void depoisDoLacoVoltaASerProibido() {
        assertEquals(1, emVola("vola_né né cava {} lanca;").size());
    }

    // f é chamada dentro de um laço, mas o lanca dela não tem laço próprio.
    @Test
    void contextoDeLacoNaoAtravessaFuncao() {
        assertEquals(List.of("2:24 lanca fora de laço"),
                problemas("car aba_car f() cava { lanca; }",
                        "vola_né né cava { ela f(); }"));
    }

    // ---- retorno ----

    @ParameterizedTest
    @ValueSource(strings = {
        "auta 1;",
        "auta 1; x = 2;",
        "né_cava x > 0 cava { auta 1; } heco cava { auta 2; }",
        "né_cava x > 0 cava { auta 1; } auta 2;",
        "car_heco x cava { car_min 1 cava { auta 1; } heco cava { auta 2; } }"})
    void corposQueSempreRetornam(String corpo) {
        assertEquals(List.of(), funcao(corpo));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "",
        "x = 1;",
        "né_cava x > 0 cava { auta 1; }",
        "né_cava x > 0 cava { auta 1; } heco cava { x = 2; }",
        "né_cava x > 0 cava { x = 2; } heco cava { auta 1; }",
        "car_heco x cava { car_min 1 cava { auta 1; } }",
        "car_heco x cava { car_min 1 cava { auta 1; } car_min 2 cava {} heco cava { auta 2; } }",
        "car_heco x cava { car_min 1 cava { auta 1; } heco cava {} }",
        "vola_né né cava { auta 1; }",
        "vola_delia (;;) cava { auta 1; }",
        "vola_canat 1 cava { auta 1; }",
        "vola_car cava { auta 1; } vola_né né;"})
    void corposQuePodemNaoRetornar(String corpo) {
        assertEquals(SEM_RETORNO, funcao(corpo));
    }

    @Test
    void procedimentoPodeChegarAoFim() {
        assertEquals(List.of(), problemas("car aba_car p() cava {}", ""));
    }

    // ---- recursão ----

    @Test
    void recursaoDiretaApontaAChamadaEReportaUmaVez() {
        assertEquals(List.of("2:34 Recursão proibida: f -> f"), funcao("auta f(x - 1) + f(x - 2);"));
    }

    @Test
    void recursaoIndiretaMostraOCicloSemOQueVemAntesDele() {
        assertEquals(List.of("4:27 Recursão proibida: a -> b -> a"), problemas(
                "car canat inicio() cava { auta a(); }\ncar canat a() cava { auta b(); }\n"
                        + "car canat b() cava { auta a(); }", ""));
    }

    @Test
    void doisCiclosIndependentesSaoDoisProblemas() {
        assertEquals(2, problemas("car aba_car a() cava { ela a(); }\ncar aba_car b() cava { ela b(); }", "").size());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "auta g(f(1));",
        "né_cava f(1) > 0 cava {} auta 1;",
        "canat y = f(1); auta y;",
        "vola_delia (; f(1) > 0; ela f(2)) cava {} auta 1;",
        "ela pet f(1); auta 1;"})
    void chamadaRecursivaEmQualquerLugar(String corpo) {
        assertEquals(1, problemas("car canat g(canat y) cava { auta y; }\ncar canat f(canat x) cava { " + corpo + " }",
                "").size());
    }

    @Test
    void chamarAMesmaFuncaoPorDoisCaminhosNaoERecursao() {
        assertEquals(List.of(), problemas("car aba_car c() cava {}\ncar aba_car b() cava { ela c(); }\n"
                + "car aba_car a() cava { ela b(); ela c(); }", "ela a(); ela b();"));
    }
}
