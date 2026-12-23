package br.edu.iff.telerin.semantica.nomes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.Fonte;
import br.edu.iff.telerin.ast.*;
import br.edu.iff.telerin.semantica.recursos.Percurso;
import br.edu.iff.telerin.semantica.simbolo.Simbolo;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

// Os programas são escritos em Telerin: a linha do diagnóstico é a do texto do teste.
class ResolvedorCorposTest {

    private static final String HAUDA = "hauda cava { leper_car led = leper(13) : dammë; }";

    // 'linhas' começam na linha 2 do arquivo; a última parte é o corpo de vola (linha 2 + n).
    private static List<String> problemas(String... linhas) {
        String[] programa = new String[linhas.length + 1];
        programa[0] = HAUDA;
        System.arraycopy(linhas, 0, programa, 1, linhas.length);
        return ResolvedorCorpos.resolver(Fonte.ast(programa)).problemas().stream()
                .map(problema -> problema.posicao() + " " + problema.mensagem()).toList();
    }

    private static List<String> emVola(String corpo) {
        return problemas("canat g = 1;", "car canat f(canat p) cava { auta p; }", "minya cava {}", "vola cava {",
                corpo, "}");
    }

    static Stream<Path> validos() throws IOException {
        try (Stream<Path> arquivos = Files.list(Path.of("testes/semantico/validos"))) {
            return arquivos.sorted().toList().stream();
        }
    }

    @ParameterizedTest
    @MethodSource("validos")
    void todoNomeDeUmProgramaValidoFicaVinculado(Path arquivo) throws IOException {
        Programa programa = Fonte.ast(Files.readString(arquivo));
        ResultadoNomes nomes = ResolvedorCorpos.resolver(programa);

        assertEquals(List.of(), nomes.problemas());
        for (Bloco corpo : Percurso.corpos(programa)) {
            for (No no : Percurso.nos(corpo)) {
                if (no instanceof Nome || no instanceof Declaracao) {
                    assertTrue(nomes.simboloDe(no).isPresent(), "sem vínculo: " + no);
                }
                if (no instanceof Condicional condicional) {
                    condicional.vinculo().ifPresent(nome -> assertTrue(nomes.simboloDe(nome).isPresent()));
                }
            }
        }
    }

    @Test
    void usoApontaParaADeclaracaoCerta() {
        Programa programa = Fonte.ast("hauda cava {}", "minya cava {}",
                "vola cava { né_cava né cava { canat a = 1; a = 2; } né_cava né cava { duinë a = 1.0; a = 2.0; } }");
        ResultadoNomes nomes = ResolvedorCorpos.resolver(programa);

        assertEquals(List.of(), nomes.problemas());
        for (ItemBloco item : programa.vola().itens()) {
            List<ItemBloco> bloco = ((Condicional) item).entao().itens();
            Simbolo declarado = nomes.simboloDe(bloco.get(0)).orElseThrow();
            assertSame(declarado, nomes.simboloDe(((Atribuicao) bloco.get(1)).alvo()).orElseThrow());
        }
    }

    @Test
    void nomeNaoDeclaradoEmCadaTipoDeUso() {
        assertEquals(List.of("6:1 Não foi declarado: x"), emVola("x = 1;"));
        assertEquals(List.of("6:1 Não foi declarado: x", "6:3 Não foi declarado: i", "6:8 Não foi declarado: y"),
                emVola("x[i] = y;"));
        assertEquals(List.of("6:5 Não foi declarado: x", "6:7 Não foi declarado: y"), emVola("ela x(y);"));
        assertEquals(List.of("6:25 Não foi declarado: x"), emVola("ela car_duimë duimë han x;"));
        assertEquals(List.of("6:20 Não foi declarado: x"), emVola("ela pet mapa_duimë x;"));
        assertEquals(List.of("6:10 Não foi declarado: x"), emVola("car_heco x cava { car_min 1 cava {} }"));
    }

    @Test
    void variavelSoFicaVisivelDepoisDoInicializador() {
        assertEquals(List.of("6:11 Não foi declarado: x"), emVola("canat x = x;"));
        assertEquals(List.of("6:1 Não foi declarado: x"), emVola("x = 1; canat x = 1;"));
    }

    @Test
    void duplicataNoMesmoEscopoApontaASegunda() {
        assertEquals(List.of("6:20 Declaração duplicada: x"), emVola("canat x = 1; canat x = 2;"));
        assertEquals(List.of("6:27 Declaração duplicada: x"), emVola("canat x = 1; glanna canat x = 2;"));
    }

    @Test
    void sombreamentoDeGlobalRecursoFuncaoEBlocoDeFora() {
        assertEquals(List.of("6:7 Sombreamento proibido: g"), emVola("canat g = 1;"));
        assertEquals(List.of("6:7 Sombreamento proibido: led"), emVola("canat led = 1;"));
        assertEquals(List.of("6:7 Sombreamento proibido: f"), emVola("canat f = 1;"));
        assertEquals(List.of("6:38 Sombreamento proibido: x"),
                emVola("canat x = 1; vola_né né cava { canat x = 2; }"));
        assertEquals(List.of("6:18 Sombreamento proibido: g"), emVola("né_cava mapa han g cava {}"));
    }

    @Test
    void blocosIrmaosPodemRepetirONome() {
        assertEquals(List.of(), emVola("né_cava né cava { canat x = 1; } heco cava { canat x = 2; }"));
    }

    @Test
    void parametroDividEscopoComOCorpoENaoSombreia() {
        assertEquals(List.of("2:30 Declaração duplicada: a"),
                problemas("car aba_car h(canat a, canat a) cava {}",
                        "minya cava {}", "vola cava {}"));
        assertEquals(List.of("2:37 Declaração duplicada: a"),
                problemas("car aba_car h(canat a) cava { canat a = 1; }", "minya cava {}", "vola cava {}"));
        assertEquals(List.of("2:21 Sombreamento proibido: led"),
                problemas("car aba_car h(canat led) cava {}", "minya cava {}", "vola cava {}"));
    }

    @Test
    void variavelDoParaCobreOLacoENaoVaza() {
        assertEquals(List.of(), emVola("vola_delia (canat i = 0; i < 3; i = i + 1) cava { ela pet i; }"));
        assertEquals(List.of("6:43 Não foi declarado: i"),
                emVola("vola_delia (canat i = 0; i < 3; ) cava {} i = 1;"));
        assertEquals(List.of(), emVola("vola_delia (canat i = 0;;) cava {} vola_delia (canat i = 0;;) cava {}"));
        assertEquals(List.of("6:41 Sombreamento proibido: i"),
                emVola("vola_delia (canat i = 0;;) cava { canat i = 1; }"));
    }

    @Test
    void condicaoDoFacaNaoEnxergaOCorpo() {
        assertEquals(List.of("6:44 Não foi declarado: x"),
                emVola("vola_car cava { né_lambë x = né; } vola_né x;"));
    }

    @Test
    void nomeDoHanEConstanteCanatMinSoNoPrimeiroBloco() {
        Programa programa = Fonte.ast("hauda cava {}", "minya cava {}",
                "vola cava { né_cava mapa han b cava { ela pet b; } heco cava {} }");
        Identificador vinculo = ((Condicional) programa.vola().itens().get(0)).vinculo().orElseThrow();
        Simbolo simbolo = ResolvedorCorpos.resolver(programa).simboloDe(vinculo).orElseThrow();
        assertEquals(TipoInteiro.CANAT_MIN, simbolo.tipo());
        assertEquals(Simbolo.Categoria.CONSTANTE, simbolo.categoria());

        assertEquals(1, emVola("né_cava mapa han b cava {} heco cava { ela pet b; }").size());
        assertEquals(1, emVola("né_cava mapa han b cava {} ela pet b;").size());
        assertEquals(List.of("6:18 Nome reservado: __b"), emVola("né_cava mapa han __b cava {}"));
    }

    @Test
    void categoriaDoUso() {
        assertEquals(List.of("6:9 Categoria inadequada para valor: f"), emVola("ela pet f;"));
        assertEquals(List.of("6:9 Categoria inadequada para valor: led"), emVola("ela pet led;"));
        assertEquals(List.of("6:5 Categoria inadequada para chamada: g"), emVola("ela g();"));
        assertEquals(List.of("6:25 Categoria inadequada para recurso: g"), emVola("ela car_duimë duimë han g;"));
        assertEquals(List.of("6:20 Categoria inadequada para recurso: g"), emVola("ela pet mapa_duimë g;"));
        assertEquals(List.of("6:7 Categoria inadequada para valor: led"), emVola("ela f(led);"));
    }

    @Test
    void recursoSoServeDeArgumentoDeCapacidade() {
        String acende = "car aba_car acende(leper_car s) cava { ela car_duimë duimë han s; }";
        assertEquals(List.of(), problemas(acende, "minya cava {}", "vola cava { ela acende(led); }"));
        assertEquals(List.of("4:37 Categoria inadequada para recurso: x"),
                problemas(acende, "minya cava {}", "vola cava { canat x = 1; ela acende(x); }"));
    }

    @Test
    void globalSoDependeDasAnteriores() {
        assertEquals(List.of(), problemas("glanna canat a = 1;", "canat b = a;", "minya cava {}", "vola cava {}"));
        assertEquals(List.of("2:11 Não foi declarado: a"),
                problemas("canat b = a;", "glanna canat a = 1;", "minya cava {}", "vola cava {}"));
        assertEquals(List.of("2:18 Não foi declarado: a"),
                problemas("glanna canat a = a;", "minya cava {}", "vola cava {}"));
        assertEquals(List.of("2:15 Chamada proibida em inicializador global: f"),
                problemas("canat b = 1 + f();", "car canat f() cava { auta 1; }", "minya cava {}", "vola cava {}"));
    }

    @Test
    void regrasDeTipoEDeNomeValemParaLocais() {
        assertEquals(List.of("6:11 Largura inválida: 7"), emVola("canat_min<7> v = 1;"));
        assertEquals(List.of("6:7 Nome reservado: __v"), emVola("canat __v = 1;"));
        assertEquals(List.of("6:1 Tipo inválido para variável: aba_car"), emVola("aba_car v = 1;"));
        assertEquals(List.of("6:8 Tipo inválido para constante: mapa_min"), emVola("glanna mapa_min v = mapa;"));
    }

    @Test
    void localDeTipoInvalidoContinuaDeclarado() {
        assertEquals(1, emVola("aba_car v = 1; v = 2; ela pet v;").size());
    }
}
