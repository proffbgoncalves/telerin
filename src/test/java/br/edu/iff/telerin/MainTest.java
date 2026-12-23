package br.edu.iff.telerin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class MainTest {

    private record Execucao(int codigo, String saida, String erros) {
    }

    private static Execucao executar(String... args) {
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        ByteArrayOutputStream erros = new ByteArrayOutputStream();
        int codigo = Main.executar(args, new PrintStream(saida, true, StandardCharsets.UTF_8),
                new PrintStream(erros, true, StandardCharsets.UTF_8));
        return new Execucao(codigo, saida.toString(StandardCharsets.UTF_8), erros.toString(StandardCharsets.UTF_8));
    }

    private static final String OPCIONAL_GLOBAL = "testes/semantico/invalidos/e21_opcional_global.tel";

    @ParameterizedTest
    @ValueSource(strings = {"", "--simbolos", "--ri"})
    void erroSemanticoSaiComCodigo1ESemSaida(String modo) {
        Execucao execucao = modo.isEmpty() ? executar(OPCIONAL_GLOBAL) : executar(modo, OPCIONAL_GLOBAL);

        assertEquals(1, execucao.codigo());
        assertEquals("", execucao.saida());
        assertEquals(OPCIONAL_GLOBAL + ":4:1: erro semântico: Tipo inválido para variável global: mapa_min",
                execucao.erros().lines().findFirst().orElseThrow());
    }

    @ParameterizedTest
    @ValueSource(strings = {"--sintatico", "--lisp", "--ast"})
    void modosAnterioresASemanticaAceitamOPrograma(String modo) {
        Execucao execucao = executar(modo, OPCIONAL_GLOBAL);
        assertEquals(0, execucao.codigo());
        assertEquals("", execucao.erros());
        assertTrue(!execucao.saida().isEmpty());
    }

    @Test
    void diagnosticosSaemEmOrdemDePosicao() {
        List<Integer> linhas = executar("testes/semantico/invalidos/01_erros_semanticos.tel").erros().lines()
                .filter(linha -> linha.contains(": erro semântico: "))
                .map(linha -> Integer.valueOf(linha.split(":")[1]))
                .toList();
        assertTrue(linhas.size() > 1);
        assertEquals(linhas.stream().sorted().toList(), linhas);
    }

    @Test
    void semArgumentosAnalisaOExemplo() {
        Execucao execucao = executar();
        assertEquals(0, execucao.codigo(), execucao.erros());
        assertTrue(execucao.saida().startsWith("programa"));
    }

    @Test
    void simbolosMostraEscopoCategoriaTipoEPosicaoNaOrdemDoArquivo() {
        Execucao execucao = executar("--simbolos", "testes/semantico/validos/03_funcoes.tel");
        List<String> linhas = execucao.saida().lines().map(linha -> linha.replaceAll(" {2,}", " ")).toList();

        assertEquals(0, execucao.codigo());
        assertEquals("ESCOPO NOME CATEGORIA TIPO POSIÇÃO", linhas.get(0));
        assertEquals("global led RECURSO leper_car 6:5", linhas.get(1));
        assertEquals("global somar FUNCAO (canat, canat) -> canat 9:1", linhas.get(2));
        assertEquals("somar a PARAMETRO canat 9:17", linhas.get(3));
        assertTrue(linhas.contains("piscar saida PARAMETRO_RECURSO leper_car 17:20"), execucao.saida());
    }

    private static List<Path> exemplosRi() throws IOException {
        return arquivos("testes/ri");
    }

    private static List<Path> arquivos(String pasta) throws IOException {
        try (Stream<Path> arquivos = Files.list(Path.of(pasta))) {
            return arquivos.filter(arquivo -> arquivo.toString().endsWith(".tel")).sorted().toList();
        }
    }

    @ParameterizedTest
    @MethodSource("exemplosRi")
    void representacaoBateComOEsperado(Path arquivo) throws IOException {
        Execucao execucao = executar("--ri", arquivo.toString());
        assertEquals(0, execucao.codigo(), execucao.erros());
        assertEquals(Files.readString(Path.of(arquivo.toString().replace(".tel", ".esperado"))),
                execucao.saida().replace(System.lineSeparator(), "\n"));
    }

    @Test
    void usoIncorretoSaiComCodigo2() {
        assertEquals(2, executar("--desconhecido").codigo());
        assertEquals(2, executar("--ast", "--lisp", OPCIONAL_GLOBAL).codigo());
        assertEquals(2, executar("a.tel", "b.tel").codigo());
        assertEquals(1, executar("nao_existe.tel").codigo());
    }

    private static final String PROGRAMA = "testes/semantico/validos/e09_secao25_programa_completo.tel";

    // Um .ino de outra compilação e um arquivo do usuário, na pasta em que o programa será gerado.
    private static Path inoAntigo(Path saida, String nome) throws IOException {
        Path pasta = Files.createDirectories(saida.resolve(nome));
        Files.writeString(pasta.resolve("anotacoes.txt"), "do usuário");
        Files.createDirectories(saida.resolve("outro"));
        Files.writeString(saida.resolve("outro/outro.ino"), "outro programa");
        return Files.writeString(pasta.resolve(nome + ".ino"), "antigo");
    }

    private static void assertOutrosArquivosIntactos(Path saida, String nome) throws IOException {
        assertEquals("do usuário", Files.readString(saida.resolve(nome).resolve("anotacoes.txt")));
        assertEquals("outro programa", Files.readString(saida.resolve("outro/outro.ino")));
    }

    @Test
    void saidaGravaOSketchEOSuporte(@TempDir Path saida) throws IOException {
        String nome = "e09_secao25_programa_completo";
        Path ino = inoAntigo(saida, nome);
        Execucao execucao = executar("--saida", saida.toString(), PROGRAMA);

        assertEquals(0, execucao.codigo(), execucao.erros());
        assertEquals(ino + System.lineSeparator(), execucao.saida());
        assertTrue(Files.readString(ino).contains("void loop()"));
        assertFalse(Files.readString(ino).contains(saida.toString()), "caminho da máquina no código gerado");
        assertEquals(Files.readString(Path.of("src/main/resources/arduino/telerin_rt.h")),
                Files.readString(ino.resolveSibling("telerin_rt.h")));
        assertOutrosArquivosIntactos(saida, nome);
    }

    @Test
    void saidaCriaAPasta(@TempDir Path saida) {
        assertEquals(0, executar(PROGRAMA, "--saida", saida.resolve("a/b").toString()).codigo());
        assertTrue(Files.exists(saida.resolve(
                "a/b/e09_secao25_programa_completo/e09_secao25_programa_completo.ino")));
    }

    private static List<Path> programasInvalidos() throws IOException {
        List<Path> todos = new ArrayList<>();
        for (String etapa : List.of("lexico", "sintatico", "semantico")) {
            todos.addAll(arquivos("testes/" + etapa + "/invalidos"));
        }
        return todos;
    }

    @ParameterizedTest
    @MethodSource("programasInvalidos")
    void programaInvalidoNaoDeixaIno(Path arquivo, @TempDir Path saida) throws IOException {
        String nome = arquivo.getFileName().toString().replace(".tel", "");
        Path ino = inoAntigo(saida, nome);
        Execucao execucao = executar("--saida", saida.toString(), arquivo.toString());

        assertEquals(1, execucao.codigo());
        assertEquals("", execucao.saida());
        assertFalse(execucao.erros().isEmpty());
        assertFalse(Files.exists(ino));
        assertOutrosArquivosIntactos(saida, nome);
    }

    @Test
    void fonteIlegivelNaoDeixaIno(@TempDir Path saida) throws IOException {
        Path ino = inoAntigo(saida, "sumiu");
        assertEquals(1, executar("--saida", saida.toString(), saida.resolve("sumiu.tel").toString()).codigo());
        assertFalse(Files.exists(ino));

        Path malformado = Files.write(saida.resolve("bytes.tel"), new byte[] {'h', (byte) 0xFF});
        ino = inoAntigo(saida, "bytes");
        assertEquals(1, executar("--saida", saida.toString(), malformado.toString()).codigo());
        assertFalse(Files.exists(ino));
    }

    @Test
    void falhaDeGravacaoSaiComCodigo1(@TempDir Path saida) throws IOException {
        // a pasta de saída é um arquivo
        Path arquivo = Files.writeString(saida.resolve("arquivo"), "x");
        Execucao execucao = executar("--saida", arquivo.toString(), PROGRAMA);
        assertEquals(1, execucao.codigo());
        assertEquals("", execucao.saida());
        assertEquals("x", Files.readString(arquivo));

        // no lugar do .ino há uma pasta
        String nome = "e09_secao25_programa_completo";
        Files.createDirectories(saida.resolve(nome).resolve(nome + ".ino"));
        assertEquals(1, executar("--saida", saida.toString(), PROGRAMA).codigo());

        // no lugar de telerin_rt.h há uma pasta com coisas dentro
        Path ino = inoAntigo(saida.resolve("b"), nome);
        Files.createDirectories(ino.resolveSibling("telerin_rt.h").resolve("x"));
        assertEquals(1, executar("--saida", saida.resolve("b").toString(), PROGRAMA).codigo());
        assertFalse(Files.exists(ino));
    }

    @Test
    void saidaSemPastaEUsoIncorreto() {
        assertEquals(2, executar("--saida").codigo());
        assertEquals(2, executar("--saida", "--ast", PROGRAMA).codigo());
        assertEquals(2, executar("--saida", "", PROGRAMA).codigo());
        assertEquals(2, executar("--ast", "--saida", "x", PROGRAMA).codigo());
    }
}
