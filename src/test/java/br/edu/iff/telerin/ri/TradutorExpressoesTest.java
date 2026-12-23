package br.edu.iff.telerin.ri;

import static org.junit.jupiter.api.Assertions.assertEquals;

import br.edu.iff.telerin.Fonte;
import br.edu.iff.telerin.ast.Constante;
import br.edu.iff.telerin.ast.Declaracao;
import br.edu.iff.telerin.ast.ItemBloco;
import br.edu.iff.telerin.ast.Programa;
import br.edu.iff.telerin.semantica.AnalisadorSemantico;
import br.edu.iff.telerin.semantica.ResultadoSemantico;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

// A expressão de cada teste é o valor da variável r, declarada em vola na linha 10, a partir da coluna 1.
class TradutorExpressoesTest {

    private static final String[] ANTES = {
        "hauda cava { leper_mapa botao = leper(2); duinë_mapa sensor = leper_duinë(0); }",
        "canat g = 1; canat_min byte = 1; duinë real = 1.0; né_lambë l = né; [canat; 3] vet = [1, 2, 3];",
        "lúmë dur = lúmë(1, 2); lúmë<lúmë_min> inicio; glanna canat LIMITE = 10; glanna [canat; 3] TAB = [4, 5, 6];",
        "car canat muda() cava { g = g + 1; auta g; }",
        "car canat soma(canat a, canat b) cava { auta a + b; }",
        "car né_lambë testa() cava { g = 0; auta né; }",
        "car canat primeiro([canat; 3] v, canat n) cava { auta v[0] + n; }",
        "minya cava { minya_lambë 9600; inicio = lúmë_min; }",
        "vola cava {"};

    // As instruções da expressão e, na última linha, o valor dela.
    private static List<String> traduzir(String declaracao) {
        List<String> fonte = new ArrayList<>(List.of(ANTES));
        fonte.add(declaracao);
        fonte.add("}");
        Programa programa = Fonte.ast(fonte.toArray(String[]::new));
        ResultadoSemantico semantica = AnalisadorSemantico.analisar(programa);
        assertEquals(List.of(), semantica.problemas());

        Ambiente ambiente = new Ambiente(semantica.nomes(), semantica.tipos().orElseThrow());
        programa.recursos().forEach(recurso -> ambiente.declarar(recurso, Variavel.Especie.RECURSO));
        for (Declaracao global : programa.globais()) {
            ambiente.declarar(global, global instanceof Constante
                    ? Variavel.Especie.CONSTANTE : Variavel.Especie.GLOBAL);
        }
        ItemBloco item = programa.vola().itens().get(0);
        br.edu.iff.telerin.ast.Variavel r = (br.edu.iff.telerin.ast.Variavel) item;
        List<Instrucao> saida = new ArrayList<>();
        Valor valor = new TradutorExpressoes(ambiente).avaliar(r.inicializador().orElseThrow(), saida);
        saida.add(new Instrucao.Retorna(Optional.of(valor)));

        ByteArrayOutputStream texto = new ByteArrayOutputStream();
        new ImpressoraRi(new PrintStream(texto, true, StandardCharsets.UTF_8)).imprimir(
                new ProgramaRi(List.of(), List.of(), List.of(), List.of(), saida));
        return texto.toString(StandardCharsets.UTF_8).lines().skip(2).map(linha -> linha.substring(2)).toList();
    }

    private static void confere(String declaracao, String... esperado) {
        assertEquals(List.of(esperado), traduzir(declaracao));
    }

    @Test
    void globalELidaAntesDaChamadaQueAMuda() {
        confere("canat r = g + muda();",
                "%1: canat = copia g",
                "%2: canat = chama muda()",
                "%3: canat = %1 + %2 ou I-RANGE @10:13",
                "retorna %3");
    }

    @Test
    void semChamadaDepoisNaoHaCopia() {
        confere("canat r = muda() + g;",
                "%1: canat = chama muda()",
                "%2: canat = %1 + g ou I-RANGE @10:18",
                "retorna %2");
    }

    @Test
    void argumentosSaoAvaliadosDaEsquerdaParaADireita() {
        confere("canat r = soma(g, soma(muda(), g));",
                "%1: canat = copia g",
                "%2: canat = chama muda()",
                "%3: canat = chama soma(%2, g)",
                "%4: canat = chama soma(%1, %3)",
                "retorna %4");
    }

    @Test
    void vetorGlobalTambemECopiado() {
        confere("canat r = primeiro(vet, muda());",
                "%1: [canat; 3] = copia vet",
                "%2: canat = chama muda()",
                "%3: canat = chama primeiro(%1, %2)",
                "retorna %3");
    }

    @Test
    void curtoCircuitoSoAvaliaOSegundoNoRamoQueODecide() {
        confere("né_lambë r = l ye testa();",
                "%1: né_lambë = l",
                "se %1",
                "  %2: né_lambë = chama testa()",
                "  %1 := %2",
                "retorna %1");
        confere("né_lambë r = l heco_ye g / g == 1;",
                "%1: né_lambë = l",
                "se %1",
                "senão",
                "  %2: canat = g / g ou I-ZERO/I-RANGE @10:26",
                "  %3: né_lambë = %2 == 1",
                "  %1 := %3",
                "retorna %1");
    }

    @Test
    void constanteCompostaEValorENomeSozinhoContinuaNome() {
        confere("canat r = LIMITE * 2 + 1;", "retorna 21");
        confere("canat r = LIMITE;", "retorna LIMITE");
        confere("canat_min r = 200;", "retorna 200");
        confere("canat r = -2147483648;", "retorna -2147483648");
        confere("[canat; 3] r = TAB;", "retorna TAB");
    }

    @Test
    void indiceDinamicoEConferidoAntesDoAcesso() {
        confere("canat r = vet[g];",
                "%1: canat = índice g de 3 ou V-INDEX @10:11",
                "%2: canat = vet[%1]",
                "retorna %2");
        confere("canat r = vet[2];", "%1: canat = vet[2]", "retorna %1");
    }

    @Test
    void conversaoSoTemFalhaQuandoOValorPodeNaoCaber() {
        confere("canat r = canat(byte);", "%1: canat = converte byte: canat_min", "retorna %1");
        confere("canat_min r = canat_min(g);",
                "%1: canat_min = converte g: canat ou I-RANGE @10:15", "retorna %1");
        confere("duinë r = duinë(g);", "%1: duinë = converte g: canat", "retorna %1");
        confere("canat r = canat(real);", "%1: canat = converte real: duinë ou I-RANGE @10:11", "retorna %1");
        confere("canat r = canat(g);", "retorna g");
        // sem sinal para com sinal da mesma largura nem sempre cabe
        confere("canat_min<32> r = canat_min<32>(g);",
                "%1: canat_min<32> = converte g: canat ou I-RANGE @10:19", "retorna %1");
    }

    @Test
    void cadaTipoTemOsSeusCodigosDeFalha() {
        confere("duinë r = real / real;", "%1: duinë = real / real ou F-ZERO/F-RANGE @10:16", "retorna %1");
        confere("lúmë r = dur - dur;", "%1: lúmë = dur - dur ou T-RANGE @10:14", "retorna %1");
        confere("lúmë r = lúmë_min - inicio;",
                "%1: lúmë<lúmë_min> = lê relógio", "%2: lúmë = %1 - inicio", "retorna %2");
        confere("canat r = -g;", "%1: canat = - g ou I-RANGE @10:11", "retorna %1");
        confere("duinë r = -real;", "%1: duinë = - real", "retorna %1");
        confere("né_lambë r = abá l;", "%1: né_lambë = abá l", "retorna %1");
    }

    @Test
    void bitsELeituras() {
        confere("canat_min r = þarma_min<8>(byte, g);",
                "%1: canat_min = þarma_min byte, g ou B-SHIFT/I-RANGE @10:15", "retorna %1");
        confere("canat_min r = abá_min<8>(byte);", "%1: canat_min = abá_min byte", "retorna %1");
        confere("né_lambë r = mapa_duimë botao == dammë;",
                "%1: duimë_dammë = lê digital botao", "%2: né_lambë = %1 == dammë", "retorna %2");
        confere("canat_min<16> r = mapa_duinë sensor;", "%1: canat_min<16> = lê analógica sensor", "retorna %1");
        confere("mapa_min r = mapa;", "%1: mapa_min = lê serial", "retorna %1");
    }

    @Test
    void listaAvaliaOsElementosEmOrdem() {
        confere("[canat; 3] r = [g, muda(), vet[0]];",
                "%1: canat = copia g",
                "%2: canat = chama muda()",
                "%3: canat = vet[0]",
                "%4: [canat; 3] = [%1, %2, %3]",
                "retorna %4");
    }
}
