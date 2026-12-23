package br.edu.iff.telerin.ri;

import static org.junit.jupiter.api.Assertions.assertEquals;

import br.edu.iff.telerin.Fonte;
import br.edu.iff.telerin.ast.Programa;
import br.edu.iff.telerin.semantica.AnalisadorSemantico;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

// Programas inteiros, para casos que o TradutorExpressoesTest não alcança: parâmetros e locais lidos
// antes de uma chamada, escrita em elemento com índice chamado e saltos entre laços aninhados.
// Os comandos de vola ficam na linha 9.
class OrdemDeAvaliacaoTest {

    private static final String[] ANTES = {
        "hauda cava { }",
        "canat g = 1; [canat; 3] vet = [1, 2, 3];",
        "car canat muda() cava { g = g + 1; auta g; } car canat_min idx() cava { g = 0; auta 1; }",
        "car canat mexe() cava { vet[0] = 9; auta 0; }",
        "car canat soma(canat a, canat b) cava { auta a + b; }",
        "car canat primeiro([canat; 3] v, canat n) cava { auta v[0]; }",
        "car canat usa(canat p, [canat; 3] v) cava { auta soma(soma(p, muda()), primeiro(v, mexe())); }",
        "car aba_car gira() cava { vola_né (né) cava { lanca; } } minya cava { }"};

    // As linhas da rotina 'cabecalho', sem o recuo dela.
    private static List<String> rotina(String vola, String cabecalho) {
        List<String> fonte = new ArrayList<>(List.of(ANTES));
        fonte.add("vola cava { " + vola + " }");
        Programa programa = Fonte.ast(fonte.toArray(String[]::new));
        ByteArrayOutputStream texto = new ByteArrayOutputStream();
        new ImpressoraRi(new PrintStream(texto, true, StandardCharsets.UTF_8))
                .imprimir(Tradutor.traduzir(programa, AnalisadorSemantico.analisar(programa)));
        List<String> linhas = texto.toString(StandardCharsets.UTF_8).lines().toList();
        List<String> corpo = new ArrayList<>();
        for (String linha : linhas.subList(linhas.indexOf(cabecalho) + 1, linhas.size())) {
            if (!linha.startsWith("  ")) {
                break;
            }
            corpo.add(linha.substring(2));
        }
        return corpo;
    }

    // Só uma global muda durante uma chamada: parâmetro e local, escalar ou vetor, não são copiados.
    @Test
    void parametroELocalNaoSaoCopiadosAntesDeUmaChamada() {
        assertEquals(List.of(
                "%1: canat = chama muda()",
                "%2: canat = chama soma(p, %1)",
                "%3: canat = chama mexe()",
                "%4: canat = chama primeiro(v, %3)",
                "%5: canat = chama soma(%2, %4)",
                "retorna %5"), rotina("", "função usa(p: canat, v: [canat; 3]): canat"));
        assertEquals(List.of(
                "x: canat = 2",
                "w: [canat; 3] = vet",
                "%1: canat = chama muda()",
                "%2: canat = chama soma(x, %1)",
                "%3: canat = chama mexe()",
                "%4: canat = chama primeiro(w, %3)",
                "%5: canat = chama soma(%2, %4)",
                "y: canat = %5"),
                rotina("canat x = 2; [canat; 3] w = vet; canat y = soma(soma(x, muda()), primeiro(w, mexe()));",
                        "vola"));
    }

    // Em vet[idx()] = soma(g, muda()): índice, conferência e só então o valor, com g lido antes de muda.
    @Test
    void escritaEmElementoConfereOIndiceAntesDeCalcularOValor() {
        assertEquals(List.of(
                "%1: canat_min = chama idx()",
                "%2: canat_min = índice %1 de 3 ou V-INDEX @9:13",
                "%3: canat = copia g",
                "%4: canat = chama muda()",
                "%5: canat = chama soma(%3, %4)",
                "vet[%2] := %5"), rotina("vet[idx()] = soma(g, muda());", "vola"));
    }

    // vola_minya dentro do laço interno vai para ele; lanca depois do laço interno sai do externo; o
    // laço da função chamada tem numeração própria.
    @Test
    void cadaSaltoLevaONumeroDoLacoMaisInterno() {
        assertEquals(List.of(
                "laço L1",
                "  %1: né_lambë = g < 3",
                "  sai de L1 se não %1",
                "corpo L1",
                "  laço L2",
                "  corpo L2",
                "    continua em L2",
                "  continua L2",
                "    %2: né_lambë = g > 5",
                "    sai de L2 se não %2",
                "  fim L2",
                "  chama gira()",
                "  sai de L1",
                "continua L1",
                "fim L1"),
                rotina("vola_né (g < 3) cava { vola_car cava { vola_minya; } vola_né (g > 5); ela gira(); lanca; }",
                        "vola"));
        assertEquals(List.of(
                "laço L1",
                "  sai de L1 se não né",
                "corpo L1",
                "  sai de L1",
                "continua L1",
                "fim L1"), rotina("", "função gira(): aba_car"));
    }
}
