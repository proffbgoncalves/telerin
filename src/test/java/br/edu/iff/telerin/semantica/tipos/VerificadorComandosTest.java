package br.edu.iff.telerin.semantica.tipos;

import static org.junit.jupiter.api.Assertions.assertEquals;

import br.edu.iff.telerin.Fonte;
import br.edu.iff.telerin.ast.Programa;
import br.edu.iff.telerin.semantica.AnalisadorSemantico;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

// Roda a análise inteira: prova também que as passadas não repetem mensagem uma da outra.
// O corpo de vola fica na linha 10.
class VerificadorComandosTest {

    private static List<String> problemas(String funcao, String vola) {
        Programa programa = Fonte.ast(
                "hauda cava { leper_car led = leper(13) : dammë; }",
                "glanna canat K = 1; glanna [canat; 2] KV = [1, 2]; canat g = 0; duinë real = 0.0;",
                "car canat somar(canat a, canat b) cava { auta a + b; }",
                "car aba_car mostrar(canat_min v) cava { ela pet_lanca v; }",
                "car [canat; 2] par() cava { auta [1, 2]; }",
                "car aba_car acende(leper_car s) cava { ela car_duimë duimë han s; }",
                funcao,
                "minya cava { minya_lambë 9600; }",
                "vola cava {",
                vola,
                "}");
        return AnalisadorSemantico.analisar(programa).problemas().stream()
                .map(problema -> problema.posicao() + " " + problema.mensagem()).toList();
    }

    private static List<String> emVola(String corpo) {
        return problemas("", corpo);
    }

    private static void umErro(String esperado, String corpo) {
        assertEquals(List.of("10:" + esperado), emVola(corpo));
    }

    // ---- declarações ----

    @Test
    void inicializadorTemOTipoDeclarado() {
        umErro("15 Tipos incompatíveis: esperado canat_min recebido né_lambë", "canat_min v = né;");
        umErro("11 Tipos incompatíveis: esperado duinë recebido canat", "duinë v = 1;");
        umErro("11 Tipos incompatíveis: esperado canat recebido canat_min", "canat v = canat_min(1);");
        umErro("15 Valor fora da faixa de canat_min: 256", "canat_min v = 256;");
    }

    @Test
    void constanteLocalExigeValorConstanteEOGuarda() {
        umErro("18 Inicializador não constante: c", "glanna canat c = g;");
        // o valor 5 de c precisa chegar ao índice e ao comando de hardware da outra passada
        umErro("50 Índice 5 fora do intervalo 0 a 1", "glanna canat c = 5; [canat; 2] v = [1, 2]; g = v[c];");
        umErro("41 Valor fora da faixa de canat_min: 256", "glanna canat_min c = 255; ela pet_min c + 1;");
    }

    @Test
    void vetorExigeOComprimentoExatoOuVetorDoMesmoTipo() {
        umErro("20 Lista vetorial espera 3 elemento(s), recebeu 2", "[canat_min; 3] v = [1, 2];");
        assertEquals(List.of(), emVola("[canat; 2] v = par(); [canat; 2] w = v; w = KV;"));
        umErro("16 Tipos incompatíveis: esperado [canat; 3] recebido [canat; 2]", "[canat; 3] v = par();");
    }

    // ---- atribuição ----

    @Test
    void alvoNaoGravavel() {
        umErro("1 Não é gravável: K", "K = 2;");
        umErro("1 Não é gravável: KV", "KV[0] = 2;");
        umErro("1 Não é gravável: KV", "KV = [1, 2];");
        umErro("1 Não é gravável: led", "led = 2;");
        umErro("1 Não é gravável: somar", "somar = 2;");
        umErro("28 Não é gravável: b", "né_cava mapa han b cava {  b = 1; }");
    }

    @Test
    void parametroDeDadoEGravavel() {
        assertEquals(List.of(), problemas("car aba_car p(canat x, [canat; 2] v) cava { x = 1; v[0] = 2; }", ""));
    }

    @Test
    void valorTemOTipoDoAlvo() {
        umErro("5 Tipos incompatíveis: esperado canat recebido duinë", "g = 1.5;");
        umErro("25 Tipos incompatíveis: esperado canat recebido né_lambë", "[canat; 1] v = [1]; g = né;");
        umErro("28 Tipos incompatíveis: esperado canat recebido né_lambë", "[canat; 1] v = [1]; v[0] = né;");
        umErro("1 Valor não é vetor: g", "g[0] = 1;");
    }

    // O erro do alvo não derruba os do valor, e o valor sem destino não gera cascata.
    @Test
    void valorDeAlvoInvalidoAindaEConferido() {
        assertEquals(List.of("10:1 Não é gravável: K", "10:7 Divisão por zero"), emVola("K = 1 / 0;"));
    }

    // ---- condições e laços ----

    @ParameterizedTest
    @ValueSource(strings = {"né_cava 1 cava {}", "vola_né 1 cava {}", "vola_delia (; 1; ) cava {}",
        "vola_car cava {} vola_né 1;"})
    void condicaoInteira(String comando) {
        umErro((comando.indexOf('1') + 1) + " Condição deve ser né_lambë: canat", comando);
    }

    @Test
    void opcionalSoComHanEHanSoComOpcional() {
        umErro("9 Condição deve ser né_lambë: mapa_min", "né_cava mapa cava {}");
        umErro("9 Condição com han deve ser mapa_min: canat", "né_cava g han b cava {}");
        assertEquals(List.of(), emVola("mapa_min m = mapa; né_cava m han b cava { ela mostrar(b); }"));
    }

    @Test
    void contagemInteiraENaoNegativa() {
        umErro("12 Contagem de vola_canat deve ser inteira: duinë", "vola_canat 1.0 cava {}");
        umErro("12 Contagem de vola_canat negativa: -1", "vola_canat -1 cava {}");
        assertEquals(List.of(), emVola("vola_canat 0 cava {} vola_canat g cava {} vola_canat canat_min(3) cava {}"));
    }

    @Test
    void errosDentroDeCadaCorpo() {
        for (String forma : List.of("né_cava né cava { %s }", "né_cava né cava {} heco cava { %s }",
                "vola_né né cava { %s }", "vola_delia (;;) cava { %s }", "vola_delia (%s;) cava {}",
                "vola_delia (;; K = 1) cava {}", "vola_car cava { %s } vola_né né;", "vola_canat 1 cava { %s }",
                "car_heco g cava { car_min 1 cava { %s } }", "car_heco g cava { car_min 1 cava {} heco cava { %s } }")) {
            assertEquals(1, emVola(forma.formatted("K = 1;")).size(), forma);
        }
    }

    // ---- seleção ----

    @Test
    void casosDuplicadosDepoisDaAvaliacao() {
        umErro("45 Caso duplicado: 1", "car_heco g cava { car_min 1 cava {} car_min 0 + 1 cava {} }");
        assertEquals(1, emVola("car_heco g cava { car_min K cava {} car_min 1 cava {} }").size());
        assertEquals(1, emVola("car_heco g > 0 cava { car_min né cava {} car_min abá aba_né cava {} }").size());
        assertEquals(1, emVola("car_heco duimë cava { car_min dammë cava {} car_min dammë cava {} }").size());
        assertEquals(List.of(), emVola("car_heco g cava { car_min 1 cava {} car_min -1 cava {} }"));
    }

    @Test
    void casoConstanteEDoTipoDoSeletor() {
        umErro("27 Valor de car_min deve ser constante", "car_heco g cava { car_min g cava {} }");
        umErro("27 Tipos incompatíveis: esperado canat recebido né_lambë", "car_heco g cava { car_min né cava {} }");
        umErro("38 Valor fora da faixa de canat_min: 256", "car_heco canat_min(1) cava { car_min 256 cava {} }");
        umErro("10 Seletor de car_heco deve ser inteiro, né_lambë ou duimë_dammë: duinë",
                "car_heco real cava { car_min 1.0 cava {} }");
    }

    // ---- chamadas ----

    @Test
    void aridade() {
        umErro("5 Chamada de somar espera 2 argumento(s), recebeu 1", "g = somar(1);");
        umErro("5 Chamada de somar espera 2 argumento(s), recebeu 3", "ela somar(1, 2, 3);");
        umErro("5 Chamada de mostrar espera 1 argumento(s), recebeu 0", "ela mostrar();");
    }

    @Test
    void tipoDosArgumentos() {
        umErro("11 Tipos incompatíveis: esperado canat recebido né_lambë", "g = somar(né, 3);");
        umErro("13 Valor fora da faixa de canat_min: 300", "ela mostrar(300);");
        umErro("13 Tipos incompatíveis: esperado canat_min recebido canat", "ela mostrar(g);");
        assertEquals(List.of(), emVola("ela mostrar(3); ela acende(led); ela somar(1, 2);"));
    }

    @Test
    void procedimentoNaoEValorEmLugarNenhum() {
        umErro("5 Procedimento mostrar não produz valor", "g = mostrar(1);");
        umErro("9 Procedimento mostrar não produz valor", "ela pet mostrar(1);");
        umErro("11 Procedimento mostrar não produz valor", "g = somar(mostrar(1), 2);");
        umErro("9 Procedimento mostrar não produz valor", "né_cava mostrar(1) cava {}");
    }

    // ---- retorno ----

    @Test
    void retornoDeFuncao() {
        assertEquals(List.of("7:31 Tipos incompatíveis: esperado canat_min recebido né_lambë"),
                problemas("car canat_min f() cava { auta né; }", ""));
        assertEquals(1, problemas("car canat f() cava { auta; }", "").size());
        assertEquals(List.of(), problemas("car [canat; 2] f() cava { auta [3, 4]; }", ""));
    }

    @Test
    void procedimentoMinyaEVolaSoUsamAutaSemValor() {
        assertEquals(List.of("7:24 Procedimento p não devolve valor: use auta;"),
                problemas("car aba_car p() cava { auta 1; }", ""));
        umErro("1 Bloco vola não devolve valor: use auta;", "auta 1;");
        assertEquals(List.of(), problemas("car aba_car p() cava { auta; }", "auta;"));
    }

    @Test
    void funcaoNuncaChamadaTambemEConferida() {
        assertEquals(1, problemas("car aba_car p() cava { canat x = né; }", "").size());
    }
}
