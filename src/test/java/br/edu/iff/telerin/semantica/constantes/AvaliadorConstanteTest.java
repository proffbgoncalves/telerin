package br.edu.iff.telerin.semantica.constantes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.ast.Binaria.Operador;
import br.edu.iff.telerin.ast.OperacaoBits;
import br.edu.iff.telerin.ast.Unaria;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import java.math.BigInteger;
import java.util.Optional;
import org.junit.jupiter.api.Test;

// O avaliador sozinho, sem AST: valores entram, valor ou mensagem saem. Os casos de borda que
// a passada de tipos só consegue exercitar por expressões completas ficam aqui diretos.
class AvaliadorConstanteTest {

    private static final TipoInteiro CANAT = TipoInteiro.CANAT;
    private static final TipoInteiro CANAT_MIN = TipoInteiro.CANAT_MIN;
    private static final TipoInteiro INT8 = new TipoInteiro(true, 8);

    private static BigInteger big(long valor) {
        return BigInteger.valueOf(valor);
    }

    private static ValorConstante.Inteiro inteiro(long valor, TipoInteiro tipo) {
        return new ValorConstante.Inteiro(big(valor), tipo);
    }

    private static ValorConstante.Real real(float valor) {
        return new ValorConstante.Real(valor);
    }

    private static ValorConstante valor(Avaliacao avaliacao) {
        if (avaliacao instanceof Avaliacao.Valor v) {
            return v.valor();
        }
        throw new AssertionError("Esperava valor, veio " + avaliacao);
    }

    private static String falha(Avaliacao avaliacao) {
        if (avaliacao instanceof Avaliacao.Falha f) {
            return f.mensagem();
        }
        throw new AssertionError("Esperava falha, veio " + avaliacao);
    }

    // ---- literais ----

    @Test
    void literalInteiroConfereAFaixaDoTipo() {
        assertEquals(inteiro(255, CANAT_MIN), valor(AvaliadorConstante.literalInteiro(big(255), CANAT_MIN)));
        assertEquals("Valor fora da faixa de canat_min: 256",
                falha(AvaliadorConstante.literalInteiro(big(256), CANAT_MIN)));
        assertEquals("Valor fora da faixa de canat<8>: 128",
                falha(AvaliadorConstante.literalInteiro(big(128), INT8)));
    }

    @Test
    void negacaoDeLiteralAdmiteOMenorValor() {
        assertEquals(inteiro(-128, INT8), valor(AvaliadorConstante.negacaoDeLiteral(big(128), INT8)));
        assertEquals("Valor fora da faixa de canat<8>: -129",
                falha(AvaliadorConstante.negacaoDeLiteral(big(129), INT8)));
        assertEquals("Valor fora da faixa de canat_min: -1",
                falha(AvaliadorConstante.negacaoDeLiteral(big(1), CANAT_MIN)));
        assertEquals(inteiro(0, CANAT_MIN), valor(AvaliadorConstante.negacaoDeLiteral(big(0), CANAT_MIN)));
    }

    @Test
    void literalRealEBinary32() {
        assertEquals(real(0.1f), valor(AvaliadorConstante.literalReal("0.1")));
        assertEquals(real(Float.MAX_VALUE), valor(AvaliadorConstante.literalReal("3.4028235e38")));
        assertEquals(real(0f), valor(AvaliadorConstante.literalReal("1e-50")));
        assertEquals("Valor fora da faixa de duinë: 1e39", falha(AvaliadorConstante.literalReal("1e39")));
        // acima do ponto médio entre o maior finito e 2^128 o arredondamento chega ao infinito
        assertEquals("Valor fora da faixa de duinë: 3.4028236e38", falha(AvaliadorConstante.literalReal("3.4028236e38")));
        assertEquals("Valor fora da faixa de duinë: 3.5e38", falha(AvaliadorConstante.literalReal("3.5e38")));
    }

    // ---- duração ----

    @Test
    void duracaoEmMilissegundosInteiros() {
        assertEquals(new ValorConstante.Duracao(1000), valor(AvaliadorConstante.duracao(big(1), big(1))));
        assertEquals(new ValorConstante.Duracao(125), valor(AvaliadorConstante.duracao(big(1), big(8))));
        assertEquals(new ValorConstante.Duracao(0), valor(AvaliadorConstante.duracao(big(0), big(7))));
        assertEquals(new ValorConstante.Duracao(AvaliadorConstante.DURACAO_MAXIMA),
                valor(AvaliadorConstante.duracao(big(4294967295L), big(1000))));
    }

    @Test
    void duracaoInvalida() {
        assertEquals("Duração inválida: lúmë(1, 3)", falha(AvaliadorConstante.duracao(big(1), big(3))));
        assertEquals("Duração inválida: lúmë(1, 0)", falha(AvaliadorConstante.duracao(big(1), big(0))));
        assertEquals("Duração inválida: lúmë(4294967296, 1000)",
                falha(AvaliadorConstante.duracao(big(4294967296L), big(1000))));
        assertEquals("Duração inválida: lúmë(-1, 1)", falha(AvaliadorConstante.duracao(big(-1), big(1))));
    }

    @Test
    void duracaoGigantescaNaoTransbordaOCalculo() {
        BigInteger enorme = new BigInteger("99999999999999999999999999");

        assertEquals("Duração inválida: lúmë(99999999999999999999999999, 1)",
                falha(AvaliadorConstante.duracao(enorme, BigInteger.ONE)));
        assertEquals(new ValorConstante.Duracao(1000),
                valor(AvaliadorConstante.duracao(enorme, enorme)));
    }

    // ---- inteiros ----

    @Test
    void divisaoPorZeroEPeloDivisorSozinho() {
        assertEquals(Optional.of("Divisão por zero"),
                AvaliadorConstante.divisaoPorZero(Operador.DIVISAO, inteiro(0, CANAT)));
        assertEquals(Optional.of("Resto por zero"),
                AvaliadorConstante.divisaoPorZero(Operador.RESTO, inteiro(0, CANAT)));
        assertEquals(Optional.of("Divisão por zero"),
                AvaliadorConstante.divisaoPorZero(Operador.DIVISAO, real(-0.0f)));
        assertTrue(AvaliadorConstante.divisaoPorZero(Operador.DIVISAO, inteiro(1, CANAT)).isEmpty());
        assertTrue(AvaliadorConstante.divisaoPorZero(Operador.SOMA, inteiro(0, CANAT)).isEmpty());
        assertTrue(AvaliadorConstante.divisaoPorZero(Operador.DIVISAO, new ValorConstante.Logico(false)).isEmpty());
    }

    @Test
    void binariaDeInteirosConfereCadaOperacao() {
        assertEquals(inteiro(255, CANAT_MIN),
                valor(AvaliadorConstante.binaria(Operador.SOMA, inteiro(200, CANAT_MIN), inteiro(55, CANAT_MIN))));
        assertEquals("Valor fora da faixa de canat_min: 256",
                falha(AvaliadorConstante.binaria(Operador.SOMA, inteiro(200, CANAT_MIN), inteiro(56, CANAT_MIN))));
        assertEquals("Valor fora da faixa de canat_min: -1",
                falha(AvaliadorConstante.binaria(Operador.SUBTRACAO, inteiro(0, CANAT_MIN), inteiro(1, CANAT_MIN))));
        assertEquals("Valor fora da faixa de canat: 2147483648", falha(AvaliadorConstante.binaria(
                Operador.MULTIPLICACAO, inteiro(65536, CANAT), inteiro(32768, CANAT))));
    }

    @Test
    void divisaoERestoSeguemAIdentidadeComTruncamentoEmDirecaoAZero() {
        for (long a : new long[] {7, -7}) {
            for (long b : new long[] {2, -2}) {
                long quociente = ((ValorConstante.Inteiro) valor(AvaliadorConstante.binaria(
                        Operador.DIVISAO, inteiro(a, CANAT), inteiro(b, CANAT)))).valor().longValueExact();
                long resto = ((ValorConstante.Inteiro) valor(AvaliadorConstante.binaria(
                        Operador.RESTO, inteiro(a, CANAT), inteiro(b, CANAT)))).valor().longValueExact();

                assertEquals(a, quociente * b + resto, a + " e " + b);
                assertEquals(a / b, quociente);
                assertEquals(a % b, resto);
            }
        }
    }

    @Test
    void menorValorComSinalPorMenosUm() {
        assertEquals("Valor fora da faixa de canat<8>: 128", falha(AvaliadorConstante.binaria(
                Operador.DIVISAO, inteiro(-128, INT8), inteiro(-1, INT8))));
        assertEquals("Resto fora da faixa de canat<8>: -128 % -1", falha(AvaliadorConstante.binaria(
                Operador.RESTO, inteiro(-128, INT8), inteiro(-1, INT8))));
        // sem sinal não existe o caso especial
        assertEquals(inteiro(0, CANAT_MIN), valor(AvaliadorConstante.binaria(
                Operador.RESTO, inteiro(255, CANAT_MIN), inteiro(1, CANAT_MIN))));
    }

    @Test
    void negacaoUnariaDeInteiro() {
        assertEquals(inteiro(-5, CANAT), valor(AvaliadorConstante.unaria(Unaria.Operador.MENOS, inteiro(5, CANAT))));
        assertEquals("Valor fora da faixa de canat<8>: 128",
                falha(AvaliadorConstante.unaria(Unaria.Operador.MENOS, inteiro(-128, INT8))));
        assertEquals(new ValorConstante.Logico(false),
                valor(AvaliadorConstante.unaria(Unaria.Operador.NEGACAO_LOGICA, new ValorConstante.Logico(true))));
    }

    @Test
    void comparacoesDeInteirosDevolvemLogico() {
        assertEquals(new ValorConstante.Logico(true),
                valor(AvaliadorConstante.binaria(Operador.MENOR, inteiro(1, CANAT), inteiro(2, CANAT))));
        assertEquals(new ValorConstante.Logico(false),
                valor(AvaliadorConstante.binaria(Operador.MAIOR_IGUAL, inteiro(1, CANAT), inteiro(2, CANAT))));
        assertEquals(new ValorConstante.Logico(true),
                valor(AvaliadorConstante.binaria(Operador.DIFERENTE, inteiro(1, CANAT), inteiro(2, CANAT))));
    }

    // ---- duinë ----

    @Test
    void duineArredondaACadaOperacaoERecusaNaoFinitos() {
        assertEquals(real(16777216f), valor(AvaliadorConstante.binaria(Operador.SOMA, real(16777216f), real(1f))));
        assertEquals(real(0.5f), valor(AvaliadorConstante.binaria(Operador.DIVISAO, real(1f), real(2f))));
        assertEquals("Resultado não finito em duinë",
                falha(AvaliadorConstante.binaria(Operador.MULTIPLICACAO, real(1e38f), real(10f))));
        assertEquals("Resultado não finito em duinë",
                falha(AvaliadorConstante.unaria(Unaria.Operador.MENOS, real(Float.POSITIVE_INFINITY))));
        assertEquals("Divisão por zero",
                falha(AvaliadorConstante.binaria(Operador.DIVISAO, real(1f), real(0f))));
    }

    @Test
    void restoDeDuineEBugDeQuemChama() {
        assertThrows(IllegalArgumentException.class,
                () -> AvaliadorConstante.binaria(Operador.RESTO, real(5f), real(2f)));
    }

    @Test
    void zeroNegativoCompareIgualAZero() {
        assertEquals(new ValorConstante.Logico(true),
                valor(AvaliadorConstante.binaria(Operador.IGUAL, real(-0.0f), real(0.0f))));
        assertEquals(new ValorConstante.Logico(false),
                valor(AvaliadorConstante.binaria(Operador.MENOR, real(-0.0f), real(0.0f))));
    }

    // ---- durações e outros valores ----

    @Test
    void duracoesSomamESubtraemDentroDaFaixa() {
        ValorConstante.Duracao metade = new ValorConstante.Duracao(500);
        ValorConstante.Duracao maxima = new ValorConstante.Duracao(AvaliadorConstante.DURACAO_MAXIMA);

        assertEquals(new ValorConstante.Duracao(1000),
                valor(AvaliadorConstante.binaria(Operador.SOMA, metade, metade)));
        assertEquals(new ValorConstante.Duracao(0),
                valor(AvaliadorConstante.binaria(Operador.SUBTRACAO, metade, metade)));
        assertEquals("Valor fora da faixa de lúmë: 4294967795",
                falha(AvaliadorConstante.binaria(Operador.SOMA, maxima, metade)));
        assertEquals("Valor fora da faixa de lúmë: -500", falha(AvaliadorConstante.binaria(
                Operador.SUBTRACAO, new ValorConstante.Duracao(0), metade)));
        assertEquals(new ValorConstante.Logico(true),
                valor(AvaliadorConstante.binaria(Operador.MENOR, metade, maxima)));
    }

    @Test
    void niveisEComparamPorIgualdade() {
        assertEquals(new ValorConstante.Logico(true), valor(AvaliadorConstante.binaria(
                Operador.IGUAL, new ValorConstante.Nivel(true), new ValorConstante.Nivel(true))));
        assertEquals(new ValorConstante.Logico(true), valor(AvaliadorConstante.binaria(
                Operador.DIFERENTE, new ValorConstante.Nivel(true), new ValorConstante.Nivel(false))));
    }

    @Test
    void operadoresLogicosSobreLogicos() {
        ValorConstante verdadeiro = new ValorConstante.Logico(true);
        ValorConstante falso = new ValorConstante.Logico(false);

        assertEquals(falso, valor(AvaliadorConstante.binaria(Operador.E, verdadeiro, falso)));
        assertEquals(verdadeiro, valor(AvaliadorConstante.binaria(Operador.OU, verdadeiro, falso)));
        assertEquals(falso, valor(AvaliadorConstante.binaria(Operador.IGUAL, verdadeiro, falso)));
    }

    @Test
    void operandosQueNaoCombinamSaoBugDeQuemChama() {
        assertThrows(IllegalArgumentException.class, () -> AvaliadorConstante.binaria(
                Operador.SOMA, inteiro(1, CANAT), real(1f)));
        assertThrows(IllegalArgumentException.class, () -> AvaliadorConstante.binaria(
                Operador.SOMA, inteiro(1, CANAT), inteiro(1, CANAT_MIN)));
        assertThrows(IllegalArgumentException.class, () -> AvaliadorConstante.unaria(
                Unaria.Operador.MENOS, new ValorConstante.Logico(true)));
    }

    // ---- conversões ----

    @Test
    void realParaInteiroTrunca() {
        assertEquals(inteiro(255, CANAT_MIN), valor(AvaliadorConstante.converter(real(255.9f), CANAT_MIN)));
        assertEquals(inteiro(-2, CANAT), valor(AvaliadorConstante.converter(real(-2.9f), CANAT)));
        assertEquals(inteiro(0, CANAT_MIN), valor(AvaliadorConstante.converter(real(-0.5f), CANAT_MIN)));
        assertEquals("Valor fora da faixa de canat_min: 256",
                falha(AvaliadorConstante.converter(real(256.0f), CANAT_MIN)));
        // 2147483647.0 em binary32 é 2147483648.0
        assertEquals("Valor fora da faixa de canat: 2147483648",
                falha(AvaliadorConstante.converter(real(2147483647.0f), CANAT)));
    }

    @Test
    void inteiroParaRealArredondaParaOMaisProximo() {
        assertEquals(real(16777216f), valor(AvaliadorConstante.converter(inteiro(16777217, CANAT), Basico.REAL)));
        assertEquals(real(16777220f), valor(AvaliadorConstante.converter(inteiro(16777219, CANAT), Basico.REAL)));
        assertEquals(real(1f), valor(AvaliadorConstante.converter(inteiro(1, CANAT), Basico.REAL)));
    }

    @Test
    void inteiroParaInteiroSoConfereAFaixa() {
        assertEquals(inteiro(200, CANAT), valor(AvaliadorConstante.converter(inteiro(200, CANAT_MIN), CANAT)));
        assertEquals("Valor fora da faixa de canat_min: 300",
                falha(AvaliadorConstante.converter(inteiro(300, CANAT), CANAT_MIN)));
        assertEquals("Valor fora da faixa de canat_min: -1",
                falha(AvaliadorConstante.converter(inteiro(-1, CANAT), CANAT_MIN)));
    }

    @Test
    void conversaoNaoNumericaEBugDeQuemChama() {
        assertThrows(IllegalArgumentException.class,
                () -> AvaliadorConstante.converter(new ValorConstante.Logico(true), CANAT));
    }

    // ---- bits ----

    private static ValorConstante byteDe(long valor, int largura) {
        return inteiro(valor, new TipoInteiro(false, largura));
    }

    @Test
    void complementoEXorComOMaximoDaLargura() {
        assertEquals(byteDe(240, 8), valor(AvaliadorConstante.operacaoBits(
                OperacaoBits.Operador.COMPLEMENTO, 8, byteDe(15, 8), Optional.empty())));
        assertEquals(byteDe(65535, 16), valor(AvaliadorConstante.operacaoBits(
                OperacaoBits.Operador.COMPLEMENTO, 16, byteDe(0, 16), Optional.empty())));
        assertEquals(byteDe(0, 32), valor(AvaliadorConstante.operacaoBits(
                OperacaoBits.Operador.COMPLEMENTO, 32, byteDe(4294967295L, 32), Optional.empty())));
    }

    @Test
    void eOuXouDeBits() {
        ValorConstante doze = byteDe(0b1100, 8);
        Optional<ValorConstante> dez = Optional.of(byteDe(0b1010, 8));

        assertEquals(byteDe(8, 8), valor(AvaliadorConstante.operacaoBits(OperacaoBits.Operador.E_BIT, 8, doze, dez)));
        assertEquals(byteDe(14, 8), valor(AvaliadorConstante.operacaoBits(OperacaoBits.Operador.OU_BIT, 8, doze, dez)));
        assertEquals(byteDe(6, 8), valor(AvaliadorConstante.operacaoBits(OperacaoBits.Operador.XOU_BIT, 8, doze, dez)));
    }

    @Test
    void deslocamentosEPerdaDeBits() {
        assertEquals(byteDe(6, 8), valor(AvaliadorConstante.operacaoBits(
                OperacaoBits.Operador.DESLOCA_ESQUERDA, 8, byteDe(3, 8), Optional.of(inteiro(1, CANAT)))));
        assertEquals(byteDe(5, 8), valor(AvaliadorConstante.operacaoBits(
                OperacaoBits.Operador.DESLOCA_DIREITA, 8, byteDe(10, 8), Optional.of(inteiro(1, CANAT)))));
        assertEquals(byteDe(1, 8), valor(AvaliadorConstante.operacaoBits(
                OperacaoBits.Operador.DESLOCA_DIREITA, 8, byteDe(128, 8), Optional.of(inteiro(7, CANAT)))));
        assertEquals("Valor fora da faixa de canat_min: 256", falha(AvaliadorConstante.operacaoBits(
                OperacaoBits.Operador.DESLOCA_ESQUERDA, 8, byteDe(128, 8), Optional.of(inteiro(1, CANAT)))));
        assertEquals("Deslocamento fora do intervalo 0 a 7: 8", falha(AvaliadorConstante.operacaoBits(
                OperacaoBits.Operador.DESLOCA_DIREITA, 8, byteDe(1, 8), Optional.of(inteiro(8, CANAT)))));
        assertEquals("Deslocamento fora do intervalo 0 a 7: -1", falha(AvaliadorConstante.operacaoBits(
                OperacaoBits.Operador.DESLOCA_ESQUERDA, 8, byteDe(1, 8), Optional.of(inteiro(-1, CANAT)))));
    }

    @Test
    void deslocamentoInvalidoDizOIntervaloDaLargura() {
        assertEquals(Optional.of("Deslocamento fora do intervalo 0 a 15: 16"),
                AvaliadorConstante.deslocamentoInvalido(16, big(16)));
        assertEquals(Optional.of("Deslocamento fora do intervalo 0 a 31: 99999999999999999999"),
                AvaliadorConstante.deslocamentoInvalido(32, new BigInteger("99999999999999999999")));
        assertEquals(Optional.of("Deslocamento fora do intervalo 0 a 7: -12345678901234567890…(5000 dígitos)"),
                AvaliadorConstante.deslocamentoInvalido(8, new BigInteger("-" + "1234567890".repeat(500))));
        assertTrue(AvaliadorConstante.deslocamentoInvalido(32, big(31)).isEmpty());
        assertTrue(AvaliadorConstante.deslocamentoInvalido(8, big(0)).isEmpty());
    }

    @Test
    void segundoOperandoQueFaltaEBug() {
        assertThrows(IllegalArgumentException.class, () -> AvaliadorConstante.operacaoBits(
                OperacaoBits.Operador.E_BIT, 8, byteDe(1, 8), Optional.empty()));
    }
}
