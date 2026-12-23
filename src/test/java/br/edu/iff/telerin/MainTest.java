package br.edu.iff.telerin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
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
}
