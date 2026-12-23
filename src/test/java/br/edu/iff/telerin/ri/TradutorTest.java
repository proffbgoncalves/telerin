package br.edu.iff.telerin.ri;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import br.edu.iff.telerin.Fonte;
import br.edu.iff.telerin.ast.Programa;
import br.edu.iff.telerin.semantica.AnalisadorSemantico;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

// Os comandos de cada teste ficam em vola, a partir da linha 5.
class TradutorTest {

    private static List<String> traduzir(String... fonte) {
        Programa programa = Fonte.ast(fonte);
        ByteArrayOutputStream texto = new ByteArrayOutputStream();
        new ImpressoraRi(new PrintStream(texto, true, StandardCharsets.UTF_8))
                .imprimir(Tradutor.traduzir(programa, AnalisadorSemantico.analisar(programa)));
        return texto.toString(StandardCharsets.UTF_8).lines().toList();
    }

    private static void vola(String comandos, String... esperado) {
        List<String> linhas = traduzir(
                "hauda cava { leper_car led = leper(13) : dammë; duinë_car motor = leper(3) : 7; }",
                "canat g = 1; [canat; 3] vet = [1, 2, 3];",
                "car canat muda() cava { g = g + 1; auta g; }",
                "minya cava { minya_lambë 9600; }  vola cava {",
                comandos, "}");
        assertEquals(List.of(esperado), linhas.subList(linhas.indexOf("vola") + 1, linhas.size()).stream()
                .map(linha -> linha.substring(2)).toList());
    }

    @Test
    void enquantoTestaAntesELancaDentroDeSelecaoSaiDoLaco() {
        vola("vola_né (g < 9) cava { car_heco g cava { car_min 1 cava { lanca; } car_min 2 cava { vola_minya; } heco cava { ela pet g; } } }",
                "laço L1",
                "  %1: né_lambë = g < 9",
                "  sai de L1 se não %1",
                "corpo L1",
                "  %2: né_lambë = g == 1",
                "  se %2",
                "    sai de L1",
                "  senão",
                "    %3: né_lambë = g == 2",
                "    se %3",
                "      continua em L1",
                "    senão",
                "      imprime g: canat",
                "continua L1",
                "fim L1");
    }

    @Test
    void paraTemEscopoEAtualizacaoEmContinua() {
        vola("vola_delia (canat i = 0; i < 3; i = i + 1) cava { vola_minya; }",
                "escopo",
                "  i: canat = 0",
                "  laço L1",
                "    %1: né_lambë = i < 3",
                "    sai de L1 se não %1",
                "  corpo L1",
                "    continua em L1",
                "  continua L1",
                "    %2: canat = i + 1 ou I-RANGE @5:39",
                "    i := %2",
                "  fim L1");
    }

    @Test
    void paraSemPartesNaoTemTeste() {
        vola("vola_delia (;;) cava { lanca; }",
                "escopo", "  laço L1", "  corpo L1", "    sai de L1", "  continua L1", "  fim L1");
    }

    @Test
    void facaTestaDepoisDoCorpo() {
        vola("vola_car cava { ela muda(); } vola_né (g < 3);",
                "laço L1", "corpo L1", "  chama muda()", "continua L1",
                "  %1: né_lambë = g < 3", "  sai de L1 se não %1", "fim L1");
    }

    @Test
    void contadoAvaliaAQuantidadeUmaVezEContaParaTras() {
        vola("vola_canat muda() cava { ela pet g; }",
                "%1: canat = chama muda()",
                "%2: canat_min<32> = contagem %1 ou R-COUNT @5:12",
                "laço L1",
                "  %3: né_lambë = %2 != 0",
                "  sai de L1 se não %3",
                "corpo L1",
                "  imprime g: canat",
                "continua L1",
                "  %4: canat_min<32> = %2 - 1",
                "  %2 := %4",
                "fim L1");
    }

    @Test
    void lancaValeParaOLacoMaisInterno() {
        vola("vola_né (né) cava { vola_né (né) cava { lanca; } vola_minya; }",
                "laço L1", "  sai de L1 se não né", "corpo L1",
                "  laço L2", "    sai de L2 se não né", "  corpo L2", "    sai de L2", "  continua L2", "  fim L2",
                "  continua em L1", "continua L1", "fim L1");
    }

    @Test
    void opcionalELidoUmaVezESoTemConteudoNoRamoPresente() {
        vola("né_cava mapa han b cava { ela pet_min b; } heco cava { ela pet g; }",
                "%1: mapa_min = lê serial",
                "%2: né_lambë = presença de %1",
                "se %2",
                "  b: canat_min = conteúdo de %1",
                "  escreve byte b",
                "senão",
                "  imprime g: canat");
    }

    @Test
    void elementoRecebeOValorDepoisDoIndiceConferido() {
        vola("vet[g] = muda();",
                "%1: canat = índice g de 3 ou V-INDEX @5:1",
                "%2: canat = chama muda()",
                "vet[%1] := %2");
    }

    @Test
    void seletorEAvaliadoUmaVezECasoVazioNaoCaiNoSeguinte() {
        vola("car_heco muda() cava { car_min 1 cava { } car_min 2 cava { ela pet 2; } }",
                "%1: canat = chama muda()",
                "%2: né_lambë = %1 == 1",
                "se %2",
                "senão",
                "  %3: né_lambë = %1 == 2",
                "  se %3",
                "    imprime 2: canat");
    }

    @Test
    void acoesEDeclaracoes() {
        vola("glanna lambë oi = \"Oi\"; glanna canat N = 2; ela pet_lanca oi; ela car_duimë duimë han led; "
                        + "ela car_duinë 128 han motor; ela lúmë_dammë lúmë(1, 2); auta;",
                "N: canat = 2",
                "imprime linha \"Oi\": lambë",
                "digital led := duimë",
                "pwm motor := 128",
                "espera 500ms",
                "retorna");
    }

    @Test
    void recursosGlobaisEFuncoesNaOrdemDoFonte() {
        List<String> linhas = traduzir(
                "hauda cava { duinë_mapa s = leper_duinë(0); leper_car a = leper(4) : duimë; }",
                "glanna canat N = 2 * 3; glanna lambë oi = \"Oi\"; canat x = N + 1; lúmë<lúmë_min> t;",
                "car aba_car p(leper_car saida, [canat; 2] v) cava { ela car_duimë dammë han saida; }",
                "minya cava { t = lúmë_min; ela p(a, [1, x]); }  vola cava { }");
        assertEquals(List.of(
                "recurso s: duinë_mapa = leper_duinë(0)",
                "recurso a: leper_car = leper(4) : duimë",
                "constante N: canat = 6",
                "global x: canat = 7",
                "global t: lúmë<lúmë_min>",
                "função p(saida: leper_car, v: [canat; 2]): aba_car",
                "  digital saida := dammë",
                "minya",
                "  %1: lúmë<lúmë_min> = lê relógio",
                "  t := %1",
                "  %2: [canat; 2] = [1, x]",
                "  chama p(a, %2)",
                "vola"), linhas);
    }

    @Test
    void programaComErroNaoETraduzido() {
        Programa programa = Fonte.ast("hauda cava { }", "minya cava { canat x = né; }  vola cava { }");
        assertThrows(IllegalArgumentException.class,
                () -> Tradutor.traduzir(programa, AnalisadorSemantico.analisar(programa)));
    }
}
