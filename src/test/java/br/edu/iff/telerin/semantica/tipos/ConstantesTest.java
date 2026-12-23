package br.edu.iff.telerin.semantica.tipos;

import static br.edu.iff.telerin.ast.Ast.P;
import static br.edu.iff.telerin.ast.Ast.bin;
import static br.edu.iff.telerin.ast.Ast.em;
import static br.edu.iff.telerin.ast.Ast.logico;
import static br.edu.iff.telerin.ast.Ast.menos;
import static br.edu.iff.telerin.ast.Ast.nivel;
import static br.edu.iff.telerin.ast.Ast.num;
import static br.edu.iff.telerin.ast.Ast.real;
import static br.edu.iff.telerin.ast.Ast.texto;
import static br.edu.iff.telerin.semantica.tipos.Cenario.bin;
import static br.edu.iff.telerin.semantica.tipos.Cenario.real;
import static br.edu.iff.telerin.semantica.tipos.Cenario.mensagens;
import static br.edu.iff.telerin.semantica.tipos.Cenario.nao;
import static br.edu.iff.telerin.semantica.tipos.Cenario.operadorDe;
import static br.edu.iff.telerin.semantica.tipos.Cenario.posicoes;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.ast.Binaria;
import br.edu.iff.telerin.ast.Binaria.Operador;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.ast.Leitura;
import br.edu.iff.telerin.ast.Nome;
import br.edu.iff.telerin.semantica.constantes.ValorConstante;
import br.edu.iff.telerin.semantica.simbolo.Simbolo;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import br.edu.iff.telerin.semantica.tipos.VerificadorTipos.Sessao;
import java.math.BigInteger;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

// Avaliação constante durante a tipagem: largura e sinal exatos, faixa a cada operação,
// divisão por zero, binary32 (seções 6.1, 22.3 e 22.7).
class ConstantesTest {

    private static final TipoInteiro CANAT = TipoInteiro.CANAT;
    private static final TipoInteiro CANAT_MIN = TipoInteiro.CANAT_MIN;
    private static final TipoInteiro CANAT_8 = new TipoInteiro(true, 8);

    private final Cenario cenario = new Cenario();

    private static ValorConstante.Inteiro inteiro(long valor, TipoInteiro tipo) {
        return new ValorConstante.Inteiro(BigInteger.valueOf(valor), tipo);
    }

    private static Expressao somaDe(String maximo) {
        return bin(Operador.SOMA, num(P, maximo), num(1));
    }

    private static Expressao negativo(long modulo) {
        return menos(num(modulo));
    }

    // ---- faixa operação a operação ----

    @Test
    void somaDeNumeraisCalculaNaLarguraEnoSinalDoContexto() {
        // canat_min x = 1 + 2;
        Sessao sessao = cenario.sessao();
        Expressao soma = bin(Operador.SOMA, num(1), num(2));

        sessao.exigir(soma, CANAT_MIN);

        assertEquals(Optional.of(inteiro(3, CANAT_MIN)), sessao.valorConstante(soma));
        assertEquals(Optional.of(BigInteger.valueOf(3)), sessao.constanteInteira(soma));
        assertTrue(sessao.resultado().semErros());
    }

    @Test
    void duzentosECinquentaECincoMaisUmEstouraCanatMin() {
        // e07 na forma da seção 22.3: canat_min x = 255 + 1;
        Sessao sessao = cenario.sessao();
        Expressao soma = bin(em(5, 20), Operador.SOMA, num(255), num(1));

        TipoSemantico tipo = sessao.exigir(soma, CANAT_MIN);

        assertEquals(Basico.ERRO, tipo);
        assertEquals(List.of("Valor fora da faixa de canat_min: 256"), mensagens(sessao));
        assertEquals(operadorDe(em(5, 20)), sessao.resultado().problemas().get(0).posicao());
        assertTrue(sessao.valorConstante(soma).isEmpty());
    }

    @Test
    void cadaOperacaoEConferidaAntesDaProxima() {
        // 200 + 100 - 50 cabe no final (250), mas 200 + 100 já estourou
        Sessao sessao = cenario.sessao();

        sessao.exigir(bin(Operador.SUBTRACAO, bin(Operador.SOMA, num(200), num(100)), num(50)), CANAT_MIN);

        assertEquals(List.of("Valor fora da faixa de canat_min: 300"), mensagens(sessao));
    }

    @Test
    void ultimoValorDeCadaTipoCabeEOSeguinteNao() {
        record Caso(TipoInteiro tipo, String maximo, String proximo) {
        }
        List<Caso> casos = List.of(
                new Caso(new TipoInteiro(true, 8), "127", "128"),
                new Caso(new TipoInteiro(true, 16), "32767", "32768"),
                new Caso(CANAT, "2147483647", "2147483648"),
                new Caso(CANAT_MIN, "255", "256"),
                new Caso(new TipoInteiro(false, 16), "65535", "65536"),
                new Caso(new TipoInteiro(false, 32), "4294967295", "4294967296"));
        for (Caso caso : casos) {
            Sessao ultimo = new Cenario().sessao();
            Sessao seguinte = new Cenario().sessao();

            ultimo.exigir(bin(Operador.SOMA, num(P, caso.maximo()), num(0)), caso.tipo());
            seguinte.exigir(somaDe(caso.maximo()), caso.tipo());

            assertTrue(ultimo.resultado().semErros(), caso.tipo().toString());
            assertEquals(List.of("Valor fora da faixa de " + caso.tipo() + ": " + caso.proximo()),
                    mensagens(seguinte), caso.tipo().toString());
        }
    }

    @Test
    void subtracaoSemSinalNaoFicaNegativa() {
        Sessao sessao = cenario.sessao();

        sessao.exigir(bin(Operador.SUBTRACAO, num(0), num(1)), CANAT_MIN);

        assertEquals(List.of("Valor fora da faixa de canat_min: -1"), mensagens(sessao));
    }

    @Test
    void multiplicacaoSemSinalDe32BitsUsaPrecisaoSuficiente() {
        // 65535 * 65537 = 4294967295 cabe em uint32_t; 65536 * 65536 = 2^32 não cabe
        TipoInteiro uint32 = new TipoInteiro(false, 32);
        Sessao sessao = cenario.sessao();
        Expressao cabe = bin(Operador.MULTIPLICACAO, num(65535), num(65537));
        Expressao estoura = bin(em(2, 1), Operador.MULTIPLICACAO, num(65536), num(65536));

        sessao.exigir(cabe, uint32);
        sessao.exigir(estoura, uint32);

        assertEquals(Optional.of(inteiro(4294967295L, uint32)), sessao.valorConstante(cabe));
        assertEquals(List.of("Valor fora da faixa de canat_min<32>: 4294967296"), mensagens(sessao));
    }

    // ---- literal com negação imediata ----

    @Test
    void menorValorComSinalSoExisteComoLiteralNegado() {
        // canat<8> x = -128;  é válido (seção 22.3)
        Sessao sessao = cenario.sessao();
        Expressao negado = negativo(128);

        TipoSemantico tipo = sessao.exigir(negado, CANAT_8);

        assertEquals(CANAT_8, tipo);
        assertEquals(Optional.of(inteiro(-128, CANAT_8)), sessao.valorConstante(negado));
        assertTrue(sessao.resultado().semErros());
    }

    @Test
    void literalSozinhoOuNegadoForaDaFaixaEErro() {
        Sessao sessao = cenario.sessao();

        sessao.exigir(num(em(1, 1), "128"), CANAT_8);
        sessao.exigir(Cenario.menos(em(2, 1), num(129)), CANAT_8);
        sessao.exigir(Cenario.menos(em(3, 1), num(1)), CANAT_MIN);

        assertEquals(List.of("Valor fora da faixa de canat<8>: 128", "Valor fora da faixa de canat<8>: -129",
                "Valor fora da faixa de canat_min: -1"), mensagens(sessao));
        assertEquals(List.of(em(1, 1), em(2, 1), em(3, 1)), posicoes(sessao));
    }

    @Test
    void menorValorDeCanatDe32Bits() {
        Sessao sessao = cenario.sessao();
        Expressao minimo = negativo(2147483648L);

        sessao.exigir(minimo, CANAT);
        sessao.exigir(Cenario.menos(em(2, 1), num(2147483649L)), CANAT);

        assertEquals(Optional.of(inteiro(-2147483648L, CANAT)), sessao.valorConstante(minimo));
        assertEquals(List.of("Valor fora da faixa de canat: -2147483649"), mensagens(sessao));
    }

    @Test
    void negarOMenorValorJaCalculadoEErro() {
        // - -128 em canat<8>: o -128 interno vale, a negação dele (128) não cabe
        Sessao sessao = cenario.sessao();

        sessao.exigir(menos(negativo(128)), CANAT_8);

        assertEquals(List.of("Valor fora da faixa de canat<8>: 128"), mensagens(sessao));
    }

    @Test
    void literalNegadoGravaOTipoDoLiteralInternoSemValor() {
        Sessao sessao = cenario.sessao();
        var interno = num(128);

        sessao.exigir(menos(interno), CANAT_8);

        assertEquals(CANAT_8, sessao.resultado().tipoDe(interno).orElseThrow());
        assertTrue(sessao.valorConstante(interno).isEmpty());
    }

    // ---- divisão e resto ----

    @Test
    void divisaoTruncaEmDirecaoAZeroEORestoSegueODividendo() {
        Sessao sessao = cenario.sessao();
        Expressao a = bin(Operador.DIVISAO, negativo(7), num(2));
        Expressao b = bin(Operador.RESTO, negativo(7), num(2));
        Expressao c = bin(Operador.DIVISAO, num(7), negativo(2));
        Expressao d = bin(Operador.RESTO, num(7), negativo(2));

        for (Expressao e : List.of(a, b, c, d)) {
            sessao.tipoDe(e);
        }

        assertEquals(Optional.of(inteiro(-3, CANAT)), sessao.valorConstante(a));
        assertEquals(Optional.of(inteiro(-1, CANAT)), sessao.valorConstante(b));
        assertEquals(Optional.of(inteiro(-3, CANAT)), sessao.valorConstante(c));
        assertEquals(Optional.of(inteiro(1, CANAT)), sessao.valorConstante(d));
        assertTrue(sessao.resultado().semErros());
    }

    @Test
    void menorValorComSinalPorMenosUmEFaixa() {
        Sessao sessao = cenario.sessao();

        sessao.exigir(bin(em(1, 1), Operador.DIVISAO, negativo(128), negativo(1)), CANAT_8);
        sessao.exigir(bin(em(2, 1), Operador.RESTO, negativo(128), negativo(1)), CANAT_8);

        assertEquals(List.of("Valor fora da faixa de canat<8>: 128",
                "Resto fora da faixa de canat<8>: -128 % -1"), mensagens(sessao));
        assertEquals(List.of(operadorDe(em(1, 1)), operadorDe(em(2, 1))), posicoes(sessao));
    }

    @Test
    void divisaoEPorZeroConstanteSaoRejeitados() {
        Sessao sessao = cenario.sessao();

        sessao.tipoDe(bin(em(1, 1), Operador.DIVISAO, num(1), num(0)));
        sessao.tipoDe(bin(em(2, 1), Operador.RESTO, num(1), num(0)));
        sessao.tipoDe(bin(em(3, 1), Operador.DIVISAO, real("1.0"), real("0.0")));
        sessao.tipoDe(bin(em(4, 1), Operador.DIVISAO, real("1.0"), menos(real("0.0"))));

        assertEquals(List.of("Divisão por zero", "Resto por zero", "Divisão por zero", "Divisão por zero"),
                mensagens(sessao));
        assertEquals(List.of(operadorDe(em(1, 1)), operadorDe(em(2, 1)), operadorDe(em(3, 1)), operadorDe(em(4, 1))),
                posicoes(sessao));
    }

    @Test
    void divisorConstanteZeroValeMesmoComDividendoDesconhecido() {
        Simbolo x = cenario.variavel("x", CANAT);
        Simbolo r = cenario.variavel("r", Basico.REAL);
        Nome a = cenario.uso(x);
        Nome b = cenario.uso(x);
        Nome c = cenario.uso(x);
        Nome d = cenario.uso(x);
        Nome e = cenario.uso(r);
        Sessao sessao = cenario.sessao();

        sessao.tipoDe(bin(em(1, 1), Operador.DIVISAO, a, num(0)));
        sessao.tipoDe(bin(em(2, 1), Operador.RESTO, b, bin(Operador.SUBTRACAO, num(1), num(1))));
        sessao.tipoDe(bin(em(3, 1), Operador.DIVISAO, e, real("0.0")));
        TipoSemantico seguro = sessao.tipoDe(bin(em(4, 1), Operador.DIVISAO, c, num(1)));
        TipoSemantico resto = sessao.tipoDe(bin(em(5, 1), Operador.RESTO, d, num(2)));

        assertEquals(List.of("Divisão por zero", "Resto por zero", "Divisão por zero"), mensagens(sessao));
        assertEquals(List.of(operadorDe(em(1, 1)), operadorDe(em(2, 1)), operadorDe(em(3, 1))), posicoes(sessao));
        assertEquals(CANAT, seguro);
        assertEquals(CANAT, resto);
    }

    @Test
    void divisaoPorZeroContinuaInvalidaSobCurtoCircuito() {
        // aba_né ye (1 / 0 == 0): o operando dispensado pelo curto-circuito continua sendo verificado
        Sessao sessao = cenario.sessao();
        Expressao divisao = bin(em(7, 18), Operador.DIVISAO, num(1), num(0));

        TipoSemantico tipo = sessao.tipoDe(bin(Operador.E, logico(false), bin(Operador.IGUAL, divisao, num(0))));

        assertEquals(Basico.ERRO, tipo);
        assertEquals(List.of("Divisão por zero"), mensagens(sessao));
        assertEquals(operadorDe(em(7, 18)), sessao.resultado().problemas().get(0).posicao());
    }

    @Test
    void divisaoPorZeroSobHecoYeComOperandoEsquerdoDesconhecido() {
        Simbolo b = cenario.variavel("b", Basico.LOGICO);
        Nome uso = cenario.uso(b);
        Sessao sessao = cenario.sessao();

        Expressao divisao = bin(em(1, 9), Operador.DIVISAO, num(1), num(0));
        sessao.tipoDe(bin(Operador.OU, uso, bin(Operador.IGUAL, divisao, num(0))));
        Expressao resto = bin(em(2, 9), Operador.RESTO, num(1), num(0));
        sessao.tipoDe(bin(em(2, 1), Operador.OU, logico(true), bin(Operador.IGUAL, resto, num(0))));

        assertEquals(List.of("Divisão por zero", "Resto por zero"), mensagens(sessao));
        assertEquals(List.of(operadorDe(em(1, 9)), operadorDe(em(2, 9))), posicoes(sessao));
    }

    // ---- duinë em binary32 ----

    @Test
    void duineArredondaACadaOperacaoParaBinary32() {
        // em double 16777216.0 + 1.0 seria 16777217.0; em binary32 volta para 16777216.0
        Sessao sessao = cenario.sessao();
        Expressao soma = bin(Operador.SOMA, real("16777216.0"), real("1.0"));
        Expressao decimais = bin(Operador.SOMA, real("0.1"), real("0.2"));

        sessao.tipoDe(soma);
        sessao.tipoDe(decimais);

        assertEquals(Optional.of(new ValorConstante.Real(16777216f)), sessao.valorConstante(soma));
        assertEquals(Optional.of(new ValorConstante.Real(0.1f + 0.2f)), sessao.valorConstante(decimais));
    }

    @Test
    void literalRealEArredondadoParaOMaisProximoBinary32() {
        Sessao sessao = cenario.sessao();
        Expressao um = real("0.1");
        Expressao exponencial = real("2.5e-2");
        Expressao maiusculo = real("1E3");

        sessao.tipoDe(um);
        sessao.tipoDe(exponencial);
        sessao.tipoDe(maiusculo);

        assertEquals(Optional.of(new ValorConstante.Real(0.1f)), sessao.valorConstante(um));
        assertEquals(Optional.of(new ValorConstante.Real(0.025f)), sessao.valorConstante(exponencial));
        assertEquals(Optional.of(new ValorConstante.Real(1000f)), sessao.valorConstante(maiusculo));
    }

    @Test
    void resultadoOuLiteralNaoFinitoEFRange() {
        Sessao sessao = cenario.sessao();

        sessao.tipoDe(real(em(1, 1), "1e39"));
        sessao.tipoDe(bin(em(2, 1), Operador.MULTIPLICACAO, real("1e38"), real("10.0")));
        sessao.tipoDe(bin(em(3, 1), Operador.SOMA, real("3.4028235e38"), real("3.4028235e38")));

        assertEquals(List.of("Valor fora da faixa de duinë: 1e39", "Resultado não finito em duinë",
                "Resultado não finito em duinë"), mensagens(sessao));
        // o literal 1e39 aponta o próprio literal; os dois resultados, o operador da operação
        assertEquals(List.of(em(1, 1), operadorDe(em(2, 1)), operadorDe(em(3, 1))), posicoes(sessao));
    }

    @Test
    void maiorFinitoEUnderflowSaoAceitos() {
        Sessao sessao = cenario.sessao();
        Expressao maior = real("3.4028235e38");
        Expressao minusculo = real("1e-50");

        sessao.tipoDe(maior);
        sessao.tipoDe(minusculo);

        assertEquals(Optional.of(new ValorConstante.Real(Float.MAX_VALUE)), sessao.valorConstante(maior));
        assertEquals(Optional.of(new ValorConstante.Real(0f)), sessao.valorConstante(minusculo));
        assertTrue(sessao.resultado().semErros());
    }

    @Test
    void zeroNegativoIgualAZeroEComparacoesDeReais() {
        Sessao sessao = cenario.sessao();
        Expressao zeros = bin(Operador.IGUAL, menos(real("0.0")), real("0.0"));
        Expressao ordem = bin(Operador.MENOR, real("1.5"), real("2.5"));
        Expressao negacao = menos(real("2.5"));

        sessao.tipoDe(zeros);
        sessao.tipoDe(ordem);
        sessao.tipoDe(negacao);

        assertEquals(Optional.of(new ValorConstante.Logico(true)), sessao.valorConstante(zeros));
        assertEquals(Optional.of(new ValorConstante.Logico(true)), sessao.valorConstante(ordem));
        assertEquals(Optional.of(new ValorConstante.Real(-2.5f)), sessao.valorConstante(negacao));
    }

    // ---- lógicos, níveis, textos ----

    @Test
    void operadoresLogicosEIgualdadesConstantesSaoCalculados() {
        Sessao sessao = cenario.sessao();
        Expressao e = bin(Operador.E, logico(true), logico(false));
        Expressao ou = bin(Operador.OU, logico(true), logico(false));
        Expressao nega = nao(logico(false));
        Expressao niveis = bin(Operador.DIFERENTE, nivel(true), nivel(false));
        Expressao iguais = bin(Operador.IGUAL, nivel(true), nivel(true));
        Expressao logicos = bin(Operador.IGUAL, logico(true), logico(false));

        for (Expressao x : List.of(e, ou, nega, niveis, iguais, logicos)) {
            sessao.tipoDe(x);
        }

        assertEquals(Optional.of(new ValorConstante.Logico(false)), sessao.valorConstante(e));
        assertEquals(Optional.of(new ValorConstante.Logico(true)), sessao.valorConstante(ou));
        assertEquals(Optional.of(new ValorConstante.Logico(true)), sessao.valorConstante(nega));
        assertEquals(Optional.of(new ValorConstante.Logico(true)), sessao.valorConstante(niveis));
        assertEquals(Optional.of(new ValorConstante.Logico(true)), sessao.valorConstante(iguais));
        assertEquals(Optional.of(new ValorConstante.Logico(false)), sessao.valorConstante(logicos));
    }

    @Test
    void literaisDeNivelETextoSaoConstantes() {
        Sessao sessao = cenario.sessao();
        Expressao alto = nivel(true);
        Expressao baixo = nivel(false);
        Expressao frase = texto("\"Ola\"");

        sessao.tipoDe(alto);
        sessao.tipoDe(baixo);
        sessao.tipoDe(frase);

        assertEquals(Optional.of(new ValorConstante.Nivel(true)), sessao.valorConstante(alto));
        assertEquals(Optional.of(new ValorConstante.Nivel(false)), sessao.valorConstante(baixo));
        assertEquals(Optional.of(new ValorConstante.Texto("\"Ola\"")), sessao.valorConstante(frase));
    }

    // ---- o que não é constante ----

    @Test
    void variavelELeituraNaoSaoConstantesEContaminamAExpressao() {
        Simbolo x = cenario.variavel("x", CANAT);
        Nome uso = cenario.uso(x);
        Sessao sessao = cenario.sessao();
        Binaria soma = bin(Operador.SOMA, uso, num(1));
        Expressao leitura = Cenario.leitura(Leitura.Tipo.SERIAL);

        sessao.tipoDe(soma);
        sessao.tipoDe(leitura);

        assertTrue(sessao.valorConstante(soma).isEmpty());
        assertFalse(sessao.constante(soma));
        assertTrue(sessao.constanteInteira(soma).isEmpty());
        assertTrue(sessao.valorConstante(leitura).isEmpty());
        // o numeral dentro da soma continua constante: só a soma não é
        assertTrue(sessao.constante(soma.direita()));
    }

    @Test
    void constanteInteiraSoRespondeParaInteiros() {
        Sessao sessao = cenario.sessao();
        Expressao real = real("2.5");
        Expressao inteiro = num(9);

        sessao.tipoDe(real);
        sessao.tipoDe(inteiro);

        assertTrue(sessao.constanteInteira(real).isEmpty());
        assertEquals(Optional.of(BigInteger.valueOf(9)), sessao.constanteInteira(inteiro));
        assertTrue(sessao.resultado().constanteInteira(real).isEmpty());
        assertEquals(Optional.of(BigInteger.valueOf(9)), sessao.resultado().constanteInteira(inteiro));
    }
}
