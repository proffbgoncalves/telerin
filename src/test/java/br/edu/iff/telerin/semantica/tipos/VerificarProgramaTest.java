package br.edu.iff.telerin.semantica.tipos;

import static br.edu.iff.telerin.ast.Ast.P;
import static br.edu.iff.telerin.ast.Ast.bin;
import static br.edu.iff.telerin.ast.Ast.constante;
import static br.edu.iff.telerin.ast.Ast.em;
import static br.edu.iff.telerin.ast.Ast.menos;
import static br.edu.iff.telerin.ast.Ast.num;
import static br.edu.iff.telerin.ast.Ast.programa;
import static br.edu.iff.telerin.ast.Ast.real;
import static br.edu.iff.telerin.ast.Ast.texto;
import static br.edu.iff.telerin.ast.Ast.tipo;
import static br.edu.iff.telerin.ast.Ast.var;
import static br.edu.iff.telerin.ast.Ast.varSemValor;
import static br.edu.iff.telerin.ast.Ast.vetor;
import static br.edu.iff.telerin.semantica.tipos.Cenario.complemento;
import static br.edu.iff.telerin.semantica.tipos.Cenario.conv;
import static br.edu.iff.telerin.semantica.tipos.Cenario.duracao;
import static br.edu.iff.telerin.semantica.tipos.Cenario.lista;
import static br.edu.iff.telerin.semantica.tipos.Cenario.mensagens;
import static br.edu.iff.telerin.semantica.tipos.Cenario.operadorDe;
import static br.edu.iff.telerin.semantica.tipos.Cenario.posicoes;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.ast.AcessoVetor;
import br.edu.iff.telerin.ast.Binaria.Operador;
import br.edu.iff.telerin.ast.Bloco;
import br.edu.iff.telerin.ast.Constante;
import br.edu.iff.telerin.ast.Declaracao;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.ast.Literal;
import br.edu.iff.telerin.ast.OperacaoBits;
import br.edu.iff.telerin.ast.Programa;
import br.edu.iff.telerin.ast.TipoSimples.Base;
import br.edu.iff.telerin.ast.Variavel;
import br.edu.iff.telerin.semantica.Diagnostico;
import br.edu.iff.telerin.semantica.constantes.ValorConstante;
import br.edu.iff.telerin.semantica.nomes.ResultadoNomes;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import java.math.BigInteger;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

// verificar(Programa, ResultadoNomes): inicializadores de constantes e variáveis globais, com
// os casos de testes/sintatico/semanticos refeitos como declarações globais (a passada de
// comandos, que cobriria os locais, é a issue #20).
class VerificarProgramaTest {

    private static final TipoInteiro CANAT_MIN = TipoInteiro.CANAT_MIN;

    private final Cenario cenario = new Cenario();

    private static Programa globais(Declaracao... declaracoes) {
        return programa(List.of(), List.of(declaracoes), List.of(), new Bloco(P, List.of()),
                new Bloco(P, List.of()));
    }

    private ResultadoTipos verificar(Programa programa) {
        ResultadoNomes nomes = this.cenario.resolver(programa);
        assertTrue(nomes.semErrosDeNomes(), "A passada de nomes do cenário deveria passar: " + nomes.problemas());
        return VerificadorTipos.verificar(programa, nomes);
    }

    private static Variavel variavel(Base base, String nome, Expressao inicializador) {
        return var(tipo(base), nome, inicializador);
    }

    private static Constante constanteDe(Base base, String nome, Expressao valor) {
        return constante(tipo(base), nome, valor);
    }

    private static ValorConstante.Inteiro inteiro(long valor, TipoInteiro tipo) {
        return new ValorConstante.Inteiro(BigInteger.valueOf(valor), tipo);
    }

    private static Diagnostico unico(ResultadoTipos resultado) {
        assertEquals(1, resultado.problemas().size(), resultado.problemas().toString());
        return resultado.problemas().get(0);
    }

    // ---- os casos dos arquivos testes/sintatico/semanticos ----

    @Test
    void e04LogicoEmCanatMin() {
        ResultadoTipos resultado = this.verificar(globais(
                variavel(Base.BYTE, "valor", new Literal(em(8, 23), Literal.Categoria.VERDADEIRO, "né"))));

        Diagnostico problema = unico(resultado);
        assertEquals("Tipos incompatíveis: esperado canat_min recebido né_lambë", problema.mensagem());
        assertEquals(em(8, 23), problema.posicao());
    }

    @Test
    void e07DuzentosECinquentaESeisEmCanatMin() {
        ResultadoTipos resultado = this.verificar(globais(
                variavel(Base.BYTE, "valor", num(em(8, 23), "256"))));

        Diagnostico problema = unico(resultado);
        assertEquals("Valor fora da faixa de canat_min: 256", problema.mensagem());
        assertEquals(em(8, 23), problema.posicao());
    }

    @Test
    void e10VetorComMenosElementosQueOTamanho() {
        ResultadoTipos resultado = this.verificar(globais(
                var(vetor(Base.BYTE, "3"), "valores", lista(em(8, 30), num(1), num(2)))));

        Diagnostico problema = unico(resultado);
        assertEquals("Lista vetorial espera 3 elemento(s), recebeu 2", problema.mensagem());
        assertEquals(em(8, 30), problema.posicao());
    }

    @Test
    void e15RealEmCanatMin() {
        ResultadoTipos resultado = this.verificar(globais(
                variavel(Base.BYTE, "valor", Cenario.real(em(8, 23), "1.5"))));

        Diagnostico problema = unico(resultado);
        assertEquals("Tipos incompatíveis: esperado canat_min recebido duinë", problema.mensagem());
        assertEquals(em(8, 23), problema.posicao());
    }

    @Test
    void e16RestoDeReais() {
        ResultadoTipos resultado = this.verificar(globais(
                variavel(Base.REAL, "valor",
                        Cenario.bin(em(8, 19), em(8, 23), Operador.RESTO, real("5.0"), real("2.0")))));

        Diagnostico problema = unico(resultado);
        assertEquals("Operador % incompatível com duinë e duinë", problema.mensagem());
        assertEquals(em(8, 23), problema.posicao());
    }

    @Test
    void e19ListaVazia() {
        ResultadoTipos resultado = this.verificar(globais(
                var(vetor(Base.BYTE, "1"), "v", lista(em(8, 24)))));

        Diagnostico problema = unico(resultado);
        assertEquals("Lista vetorial vazia", problema.mensagem());
        assertEquals(em(8, 24), problema.posicao());
    }

    @Test
    void e23DuracaoNaoInteira() {
        ResultadoTipos resultado = this.verificar(globais(
                variavel(Base.DURACAO, "d", duracao(em(8, 20), "1", "3"))));

        Diagnostico problema = unico(resultado);
        assertEquals("Duração inválida: lúmë(1, 3)", problema.mensagem());
        assertEquals(em(8, 20), problema.posicao());
    }

    @Test
    void e24ConversaoForaDaFaixa() {
        ResultadoTipos resultado = this.verificar(globais(
                variavel(Base.BYTE, "v", conv(em(8, 19), Base.BYTE, real("256.0")))));

        Diagnostico problema = unico(resultado);
        assertEquals("Valor fora da faixa de canat_min: 256", problema.mensagem());
        assertEquals(em(8, 19), problema.posicao());
    }

    @Test
    void e32DeslocamentoQuePerdeBitsEContagemInvalida() {
        OperacaoBits perde = Cenario.bits(em(8, 19), OperacaoBits.Operador.DESLOCA_ESQUERDA, em(8, 29), "8",
                num(128), num(1));
        OperacaoBits contagem = Cenario.bits(em(9, 19), OperacaoBits.Operador.DESLOCA_DIREITA, em(9, 29), "8",
                num(1), num(em(9, 35), "8"));
        ResultadoTipos resultado = this.verificar(globais(
                variavel(Base.BYTE, "a", perde),
                variavel(Base.BYTE, "b", contagem)));

        assertEquals(List.of("Valor fora da faixa de canat_min: 256", "Deslocamento fora do intervalo 0 a 7: 8"),
                mensagens(resultado));
        assertEquals(em(8, 19), resultado.problemas().get(0).posicao());
        assertEquals(em(9, 35), resultado.problemas().get(1).posicao());
    }

    // ---- exemplos da seção 22.3 ----

    @Test
    void somaDeNumeraisEmCanatMinCalculaEm8Bits() {
        Expressao soma = bin(Operador.SOMA, num(1), num(2));
        ResultadoTipos resultado = this.verificar(globais(variavel(Base.BYTE, "x", soma)));

        assertTrue(resultado.semErros());
        assertEquals(Optional.of(inteiro(3, CANAT_MIN)), resultado.valorConstante(soma));
        assertEquals(Optional.of(CANAT_MIN), resultado.tipoDe(soma));
    }

    @Test
    void duzentosECinquentaECincoMaisUmEstouraOitoBits() {
        ResultadoTipos resultado = this.verificar(globais(
                variavel(Base.BYTE, "x", Cenario.bin(em(5, 22), Operador.SOMA, num(255), num(1)))));

        Diagnostico problema = unico(resultado);
        assertEquals("Valor fora da faixa de canat_min: 256", problema.mensagem());
        assertEquals(operadorDe(em(5, 22)), problema.posicao());
    }

    @Test
    void canatMinNaoEImplicitamenteCanat() {
        // canat x = canat_min(1);
        ResultadoTipos resultado = this.verificar(globais(
                variavel(Base.INTEIRO, "x", conv(em(6, 17), Base.BYTE, num(1)))));

        Diagnostico problema = unico(resultado);
        assertEquals("Tipos incompatíveis: esperado canat recebido canat_min", problema.mensagem());
        assertEquals(em(6, 17), problema.posicao());
    }

    @Test
    void menosCentoEVinteEOitoValeEmCanatDe8Bits() {
        Expressao negativo = menos(num(128));
        ResultadoTipos resultado = this.verificar(globais(var(tipo(Base.INTEIRO, "8"), "x", negativo)));

        assertTrue(resultado.semErros());
        assertEquals(Optional.of(inteiro(-128, new TipoInteiro(true, 8))), resultado.valorConstante(negativo));
    }

    @Test
    void inteiroMaisDuineNaoValeMais() {
        ResultadoTipos resultado = this.verificar(globais(
                variavel(Base.REAL, "x", Cenario.bin(em(2, 20), Operador.SOMA, num(1), real("0.5")))));

        // o numeral nunca vira duinë: o operador acusa canat e duinë
        assertEquals(List.of("Operador + incompatível com canat e duinë"), mensagens(resultado));
        assertEquals(List.of(operadorDe(em(2, 20))), posicoes(resultado));
    }

    // ---- constantes que se referem a outras ----

    @Test
    void constanteEmUsoNoInicializadorSeguinteTemOValorDela() {
        Expressao soma = bin(Operador.SOMA, this.cenario.usoGlobal("a"), num(5));
        ResultadoTipos resultado = this.verificar(globais(
                constanteDe(Base.BYTE, "a", num(10)),
                constanteDe(Base.BYTE, "b", soma)));

        assertTrue(resultado.semErros());
        assertEquals(Optional.of(inteiro(15, CANAT_MIN)), resultado.valorConstante(soma));
        assertEquals(Optional.of(BigInteger.valueOf(15)), resultado.constanteInteira(soma));
    }

    @Test
    void faixaTambemVaiSendoConferidaComAsConstantesNomeadas() {
        ResultadoTipos resultado = this.verificar(globais(
                constanteDe(Base.BYTE, "a", num(10)),
                constanteDe(Base.BYTE, "b", Cenario.bin(em(3, 22), Operador.MULTIPLICACAO,
                        this.cenario.usoGlobal("a"), num(30)))));

        Diagnostico problema = unico(resultado);
        assertEquals("Valor fora da faixa de canat_min: 300", problema.mensagem());
        assertEquals(operadorDe(em(3, 22)), problema.posicao());
    }

    @Test
    void constanteComErroNaoEspalhaMensagemPelasReferencias() {
        ResultadoTipos resultado = this.verificar(globais(
                constanteDe(Base.BYTE, "a", num(em(1, 30), "256")),
                constanteDe(Base.BYTE, "b", bin(Operador.SOMA, this.cenario.usoGlobal("a"), num(1))),
                variavel(Base.BYTE, "c", this.cenario.usoGlobal("a"))));

        Diagnostico problema = unico(resultado);
        assertEquals("Valor fora da faixa de canat_min: 256", problema.mensagem());
        assertEquals(em(1, 30), problema.posicao());
    }

    @Test
    void constanteDeTextoPropagaParaQuemAUsa() {
        Expressao uso = this.cenario.usoGlobal("saudacao");
        ResultadoTipos resultado = this.verificar(globais(
                constanteDe(Base.TEXTO, "saudacao", texto("\"oi\"")),
                constanteDe(Base.TEXTO, "mensagem", uso)));

        assertTrue(resultado.semErros());
        assertEquals(Optional.of(new ValorConstante.Texto("\"oi\"")), resultado.valorConstante(uso));
    }

    @Test
    void constanteVetorialGuardaOsValoresDosElementos() {
        Expressao uso = this.cenario.usoGlobal("v");
        ResultadoTipos resultado = this.verificar(globais(
                constante(vetor(Base.BYTE, "2"), "v", lista(num(1), num(2))),
                var(vetor(Base.BYTE, "2"), "w", uso)));

        assertTrue(resultado.semErros());
        assertEquals(Optional.of(new ValorConstante.Vetor(List.of(inteiro(1, CANAT_MIN), inteiro(2, CANAT_MIN)))),
                resultado.valorConstante(uso));
    }

    // ---- inicializador precisa ser constante (seção 22.2) ----

    @Test
    void variavelGlobalNaoEConstante() {
        ResultadoTipos resultado = this.verificar(globais(
                variavel(Base.BYTE, "x", num(1)),
                variavel(Base.BYTE, "y", Cenario.bin(em(2, 20), Operador.SOMA, this.cenario.usoGlobal("x"),
                        num(1)))));

        Diagnostico problema = unico(resultado);
        assertEquals("Inicializador não constante: y", problema.mensagem());
        // "não constante" aponta o inicializador inteiro (início da expressão), não o operador
        assertEquals(em(2, 20), problema.posicao());
    }

    @Test
    void constanteNomeadaDeValorNaoConstanteEErro() {
        ResultadoTipos resultado = this.verificar(globais(
                variavel(Base.BYTE, "x", num(1)),
                constanteDe(Base.BYTE, "k", this.cenario.usoGlobal("x"))));

        assertEquals(List.of("Inicializador não constante: k"), mensagens(resultado));
    }

    @Test
    void indexarConstanteVetorialNaoGeraConstante() {
        ResultadoTipos resultado = this.verificar(globais(
                constante(vetor(Base.BYTE, "2"), "v", lista(num(1), num(2))),
                variavel(Base.BYTE, "x", new AcessoVetor(em(3, 20),
                        this.cenario.usoGlobal("v"), num(0)))));

        assertEquals(List.of("Inicializador não constante: x"), mensagens(resultado));
    }

    @Test
    void instanteGlobalSemValorNaoPedeInicializador() {
        ResultadoTipos resultado = this.verificar(globais(
                varSemValor(tipo(Base.INSTANTE), "inicio")));

        assertTrue(resultado.semErros());
    }

    @Test
    void operacaoPorBitSobreConstantesETambemConstante() {
        Expressao negacao = complemento("8", num(15));
        ResultadoTipos resultado = this.verificar(globais(variavel(Base.BYTE, "mascara", negacao)));

        assertTrue(resultado.semErros());
        assertEquals(Optional.of(inteiro(240, CANAT_MIN)), resultado.valorConstante(negacao));
    }

    // ---- contrato da passada ----

    @Test
    void recusaRodarSobreNomesComErros() {
        // dois globais com o mesmo nome: a passada de nomes já falha
        Programa programa = globais(variavel(Base.BYTE, "x", num(1)), variavel(Base.BYTE, "x", num(2)));
        ResultadoNomes nomes = this.cenario.resolver(programa);

        assertFalse(nomes.semErrosDeNomes());
        assertThrows(IllegalStateException.class, () -> VerificadorTipos.verificar(programa, nomes));
        assertThrows(IllegalStateException.class, () -> VerificadorTipos.sessao(nomes));
    }

    @Test
    void recusaArgumentosNulos() {
        Programa programa = globais();
        ResultadoNomes nomes = this.cenario.resolver(programa);

        assertThrows(NullPointerException.class, () -> VerificadorTipos.verificar(null, nomes));
        assertThrows(NullPointerException.class, () -> VerificadorTipos.verificar(programa, null));
        assertThrows(NullPointerException.class, () -> VerificadorTipos.sessao(null));
    }

    @Test
    void programaSemGlobaisNaoTemProblemasNemTipos() {
        ResultadoTipos resultado = this.verificar(globais());

        assertTrue(resultado.semErros());
        assertTrue(resultado.tipos().isEmpty());
    }

    @Test
    void problemasSaemOrdenadosPorPosicao() {
        ResultadoTipos resultado = this.verificar(globais(
                variavel(Base.BYTE, "a", num(em(9, 5), "256")),
                variavel(Base.BYTE, "b", num(em(2, 7), "300")),
                variavel(Base.BYTE, "c", num(em(2, 3), "999"))));

        assertEquals(List.of(em(2, 3), em(2, 7), em(9, 5)),
                resultado.problemas().stream().map(Diagnostico::posicao).toList());
    }

    @Test
    void verificarDuasVezesDaOMesmoResultado() {
        Programa programa = globais(
                variavel(Base.BYTE, "a", num(em(1, 5), "256")),
                variavel(Base.REAL, "b", num(em(2, 5), "1")));
        ResultadoNomes nomes = this.cenario.resolver(programa);

        ResultadoTipos primeiro = VerificadorTipos.verificar(programa, nomes);
        ResultadoTipos segundo = VerificadorTipos.verificar(programa, nomes);

        assertEquals(primeiro.problemas(), segundo.problemas());
        assertEquals(2, primeiro.problemas().size());
    }

    @Test
    void larguraInvalidaNoTipoDeclaradoJaBarraNaPassadaDeNomes() {
        // a largura inválida é mensagem da passada de nomes; a de tipos nem chega a rodar
        Programa programa = globais(var(tipo(Base.INTEIRO, "7"), "x", num(1)));
        ResultadoNomes nomes = this.cenario.resolver(programa);

        assertFalse(nomes.semErrosDeNomes());
        assertThrows(IllegalStateException.class, () -> VerificadorTipos.verificar(programa, nomes));
    }
}
