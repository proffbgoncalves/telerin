package br.edu.iff.telerin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.ast.*;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.antlr.v4.runtime.ParserRuleContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class ConstrutorAstTest {

    private static Stream<Path> arquivos(String pasta) throws IOException {
        try (Stream<Path> arquivos = Files.list(Path.of(pasta))) {
            return arquivos.filter(arquivo -> arquivo.toString().endsWith(".tel")).sorted().toList().stream();
        }
    }

    static Stream<Path> corpus() throws IOException {
        return Stream.concat(arquivos("testes/sintatico/validos"), arquivos("testes/sintatico/semanticos"));
    }

    static Stream<Path> exemplos() throws IOException {
        return arquivos("testes/ast");
    }

    private static Expressao expressao(String texto) {
        Programa programa = Fonte.ast("hauda cava {}", "minya cava {", "canat x = " + texto + ";", "}", "vola cava {}");
        return ((Variavel) programa.minya().itens().get(0)).inicializador().orElseThrow();
    }

    private static ItemBloco comando(String texto) {
        return Fonte.ast("hauda cava {}", "minya cava {", texto, "}", "vola cava {}").minya().itens().get(0);
    }

    @ParameterizedTest
    @MethodSource("corpus")
    void todoProgramaDaEtapa2ConstroiAst(Path arquivo) throws IOException {
        Programa programa = Fonte.ast(Files.readString(arquivo));
        new ImpressoraAst(new PrintStream(new ByteArrayOutputStream())).imprimir(programa);
    }

    @Test
    void oCorpusTemOs16ValidosEOs35Semanticos() throws IOException {
        assertEquals(51, corpus().count());
        assertEquals(3, exemplos().count());
    }

    @ParameterizedTest
    @MethodSource("exemplos")
    void modoAstImprimeOExemploEsperado(Path arquivo) throws IOException {
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        int codigo = Main.executar(new String[] {"--ast", arquivo.toString()},
                new PrintStream(saida, true, StandardCharsets.UTF_8), System.err);

        assertEquals(0, codigo);
        Path esperado = Path.of(arquivo.toString().replace(".tel", ".esperado"));
        assertEquals(Files.readString(esperado).lines().toList(),
                saida.toString(StandardCharsets.UTF_8).lines().toList());
    }

    @Test
    void cadeiaAssociaAEsquerdaEGuardaAPosicaoDeCadaOperador() {
        Binaria fora = assertInstanceOf(Binaria.class, expressao("1 - 2 + 3"));
        Binaria dentro = assertInstanceOf(Binaria.class, fora.esquerda());

        assertEquals(Binaria.Operador.SOMA, fora.operador());
        assertEquals(Binaria.Operador.SUBTRACAO, dentro.operador());
        assertEquals(new Posicao(3, 11), fora.posicao());
        assertEquals(new Posicao(3, 11), dentro.posicao());
        assertEquals(new Posicao(3, 17), fora.posicaoOperador());
        assertEquals(new Posicao(3, 13), dentro.posicaoOperador());
    }

    @Test
    void parentesesNaoGeramNoMasMudamAArvore() {
        Binaria fora = assertInstanceOf(Binaria.class, expressao("1 - (2 + 3)"));
        assertInstanceOf(Literal.class, fora.esquerda());
        assertEquals(Binaria.Operador.SOMA, assertInstanceOf(Binaria.class, fora.direita()).operador());
        assertInstanceOf(Literal.class, expressao("((7))"));
    }

    @ParameterizedTest
    @CsvSource({"+, SOMA", "-, SUBTRACAO", "*, MULTIPLICACAO", "/, DIVISAO", "%, RESTO", "<, MENOR",
        "<=, MENOR_IGUAL", ">, MAIOR", ">=, MAIOR_IGUAL", "==, IGUAL", "!=, DIFERENTE", "ye, E", "heco_ye, OU"})
    void cadaOperadorBinario(String lexema, Binaria.Operador esperado) {
        assertEquals(esperado, ((Binaria) expressao("a " + lexema + " b")).operador());
        assertEquals(esperado.lexema(), lexema);
    }

    @ParameterizedTest
    @CsvSource({"ye_min, E_BIT", "heco_min, OU_BIT", "heco_aba, XOU_BIT", "þarma_min, DESLOCA_ESQUERDA",
        "forma_min, DESLOCA_DIREITA"})
    void cadaOperacaoDeBits(String palavra, OperacaoBits.Operador esperado) {
        assertEquals(esperado, ((OperacaoBits) expressao(palavra + "<8>(a, b)")).operador());
    }

    @Test
    void complementoTemUmOperandoSo() {
        OperacaoBits bits = (OperacaoBits) expressao("abá_min<16>(a)");
        assertEquals(OperacaoBits.Operador.COMPLEMENTO, bits.operador());
        assertEquals("16", bits.largura().lexema());
        assertTrue(bits.segundo().isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"canat, INTEIRO", "canat_min, BYTE", "duinë, REAL", "né_lambë, LOGICO", "duimë_dammë, NIVEL",
        "lúmë, DURACAO", "lúmë<lúmë_min>, INSTANTE", "lambë, TEXTO", "mapa_min, OPCIONAL", "aba_car, VAZIO",
        "leper_car, SAIDA_DIGITAL", "leper_mapa, ENTRADA_DIGITAL", "leper_duimë, ENTRADA_PULLUP",
        "duinë_mapa, ENTRADA_ANALOGICA", "duinë_car, SAIDA_PWM"})
    void cadaTipoSimples(String palavra, TipoSimples.Base esperado) {
        Variavel variavel = (Variavel) comando(palavra + " x = 1;");
        assertEquals(esperado, ((TipoSimples) variavel.tipo()).base());
    }

    @ParameterizedTest
    @CsvSource({"0x1F, INTEIRO", "0b01, INTEIRO", "2.5e-2, REAL", "né, VERDADEIRO", "aba_né, FALSO",
        "duimë, ALTO", "dammë, BAIXO"})
    void literalGuardaOLexemaComoVeio(String lexema, Literal.Categoria esperada) {
        Literal literal = (Literal) expressao(lexema);
        assertEquals(esperada, literal.categoria());
        assertEquals(lexema, literal.lexema());
    }

    @ParameterizedTest
    @CsvSource({"ela pet 1;, IMPRIME", "ela pet_lanca 1;, IMPRIME_LINHA", "ela pet_min 1;, ESCREVE_BYTE"})
    void cadaImpressao(String texto, Impressao.Modo esperado) {
        assertEquals(esperado, ((Impressao) comando(texto)).modo());
    }

    @Test
    void paraComPartesVaziasOuComChamada() {
        Para vazio = (Para) comando("vola_delia (;;) cava {}");
        assertTrue(vazio.inicio().isEmpty() && vazio.condicao().isEmpty() && vazio.atualizacao().isEmpty());

        Para cheio = (Para) comando("vola_delia (ela f(); ; ela g()) cava {}");
        assertEquals("f", ((ComandoChamada) cheio.inicio().orElseThrow()).chamada().funcao().texto());
        assertEquals("g", ((ComandoChamada) cheio.atualizacao().orElseThrow()).chamada().funcao().texto());
    }

    @Test
    void vinculoDoHanESenaoFicamNosLugaresCertos() {
        Condicional comHan = (Condicional) comando("né_cava mapa han b cava { lanca; } heco cava {}");
        assertEquals("b", comHan.vinculo().orElseThrow().texto());
        assertEquals(1, comHan.entao().itens().size());
        assertEquals(0, comHan.senao().orElseThrow().itens().size());
    }

    // Sem visitX para a regra, o construtor falha alto em vez de devolver null.
    @Test
    void regraNaoTratadaLancaExcecao() {
        AnaliseSintatica analise = new AnaliseSintatica("hauda cava {} minya cava {} vola cava {}", "t", System.err);
        ParserRuleContext hauda = analise.programa().orElseThrow().blocoHauda();
        assertThrows(IllegalStateException.class, () -> hauda.accept(new ConstrutorAst()));
    }

    @Test
    void erroLexicoOuSintaticoParaAntesDaAst() throws IOException {
        for (Path arquivo : List.of(Path.of("testes/lexico/invalidos"), Path.of("testes/sintatico/invalidos"))) {
            Path primeiro = arquivos(arquivo.toString()).findFirst().orElseThrow();
            ByteArrayOutputStream saida = new ByteArrayOutputStream();
            PrintStream erros = new PrintStream(new ByteArrayOutputStream());
            assertEquals(1, Main.executar(new String[] {"--ast", primeiro.toString()}, new PrintStream(saida), erros));
            assertEquals(0, saida.size());
        }
    }
}
