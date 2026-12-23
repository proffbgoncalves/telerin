package br.edu.iff.telerin.semantica.tipos;

import static br.edu.iff.telerin.ast.Ast.P;
import static br.edu.iff.telerin.ast.Ast.em;
import static br.edu.iff.telerin.ast.Ast.logico;
import static br.edu.iff.telerin.ast.Ast.menos;
import static br.edu.iff.telerin.ast.Ast.nivel;
import static br.edu.iff.telerin.ast.Ast.num;
import static br.edu.iff.telerin.ast.Ast.texto;
import static br.edu.iff.telerin.ast.OperacaoBits.Operador.DESLOCA_DIREITA;
import static br.edu.iff.telerin.ast.OperacaoBits.Operador.DESLOCA_ESQUERDA;
import static br.edu.iff.telerin.ast.OperacaoBits.Operador.E_BIT;
import static br.edu.iff.telerin.ast.OperacaoBits.Operador.OU_BIT;
import static br.edu.iff.telerin.ast.OperacaoBits.Operador.XOU_BIT;
import static br.edu.iff.telerin.semantica.tipos.Cenario.bits;
import static br.edu.iff.telerin.semantica.tipos.Cenario.complemento;
import static br.edu.iff.telerin.semantica.tipos.Cenario.conv;
import static br.edu.iff.telerin.semantica.tipos.Cenario.duracao;
import static br.edu.iff.telerin.semantica.tipos.Cenario.mensagens;
import static br.edu.iff.telerin.semantica.tipos.Cenario.operadorDe;
import static br.edu.iff.telerin.semantica.tipos.Cenario.posicoes;
import static br.edu.iff.telerin.ast.Ast.real;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.ast.Binaria;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.ast.Nome;
import br.edu.iff.telerin.ast.TipoSimples.Base;
import br.edu.iff.telerin.semantica.constantes.ValorConstante;
import br.edu.iff.telerin.semantica.simbolo.Simbolo;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import br.edu.iff.telerin.semantica.tipo.Vetor;
import br.edu.iff.telerin.semantica.tipos.VerificadorTipos.Sessao;
import java.math.BigInteger;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

// Conversões tipo(expr), duração lúmë(n, d) e operações por bit (seções 6.1.2, 9.1, 22.3, 22.4).
class ConversoesEBitsTest {

    private static final TipoInteiro CANAT = TipoInteiro.CANAT;
    private static final TipoInteiro CANAT_MIN = TipoInteiro.CANAT_MIN;
    private static final TipoInteiro CANAT_MIN_16 = new TipoInteiro(false, 16);

    private final Cenario cenario = new Cenario();

    private static ValorConstante.Inteiro inteiro(long valor, TipoInteiro tipo) {
        return new ValorConstante.Inteiro(BigInteger.valueOf(valor), tipo);
    }

    private static Optional<ValorConstante> valor(Sessao sessao, Expressao expressao) {
        return sessao.valorConstante(expressao);
    }

    // ---- duinë para inteiro ----

    @Test
    void duineParaInteiroTruncaEmDirecaoAZero() {
        Sessao sessao = cenario.sessao();
        Expressao negativo = conv(P, Base.INTEIRO, menos(real("2.9")));
        Expressao positivo = conv(P, Base.BYTE, real("255.9"));
        Expressao meioNegativo = conv(P, Base.BYTE, menos(real("0.5")));

        assertEquals(CANAT, sessao.tipoDe(negativo));
        assertEquals(CANAT_MIN, sessao.tipoDe(positivo));
        assertEquals(CANAT_MIN, sessao.tipoDe(meioNegativo));

        assertEquals(Optional.of(inteiro(-2, CANAT)), valor(sessao, negativo));
        assertEquals(Optional.of(inteiro(255, CANAT_MIN)), valor(sessao, positivo));
        assertEquals(Optional.of(inteiro(0, CANAT_MIN)), valor(sessao, meioNegativo));
        assertTrue(sessao.resultado().semErros());
    }

    @Test
    void conversaoForaDaFaixaEErroNaConversao() {
        // e24: canat_min v = canat_min(256.0);
        Sessao sessao = cenario.sessao();

        TipoSemantico tipo = sessao.tipoDe(conv(em(8, 19), Base.BYTE, real("256.0")));
        sessao.tipoDe(conv(em(9, 1), Base.BYTE, menos(real("1.0"))));

        assertEquals(Basico.ERRO, tipo);
        assertEquals(List.of("Valor fora da faixa de canat_min: 256", "Valor fora da faixa de canat_min: -1"),
                mensagens(sessao));
        assertEquals(em(8, 19), sessao.resultado().problemas().get(0).posicao());
    }

    @Test
    void limiteInteiroNaoRepresentavelEmBinary32CaiParaCima() {
        // 2147483647.0 vira 2147483648.0 em binary32: acima do maior canat
        Sessao sessao = cenario.sessao();

        sessao.tipoDe(conv(P, Base.INTEIRO, real("2147483647.0")));

        assertEquals(List.of("Valor fora da faixa de canat: 2147483648"), mensagens(sessao));
    }

    // ---- inteiro para inteiro e para duinë ----

    @Test
    void inteiroParaInteiroConfereAFaixaSemTruncarBits() {
        Sessao sessao = cenario.sessao();
        Expressao cabe = conv(P, Base.BYTE, num(200));
        Expressao deCanatMinParaCanat8 = conv(em(2, 1), Base.INTEIRO, "8", conv(P, Base.BYTE, num(200)));

        sessao.tipoDe(cabe);
        sessao.tipoDe(conv(em(1, 1), Base.BYTE, num(300)));
        sessao.tipoDe(conv(em(3, 1), Base.BYTE, menos(num(1))));
        sessao.tipoDe(deCanatMinParaCanat8);

        assertEquals(Optional.of(inteiro(200, CANAT_MIN)), valor(sessao, cabe));
        assertEquals(List.of("Valor fora da faixa de canat_min: 300", "Valor fora da faixa de canat<8>: 200",
                "Valor fora da faixa de canat_min: -1"), mensagens(sessao));
        assertEquals(List.of(em(1, 1), em(2, 1), em(3, 1)), posicoes(sessao));
    }

    @Test
    void inteiroParaDuineArredondaParaBinary32() {
        Sessao sessao = cenario.sessao();
        Expressao exato = conv(P, Base.REAL, num(1));
        Expressao perde = conv(P, Base.REAL, num(16777217));
        Expressao empatePar = conv(P, Base.REAL, num(16777219));
        Expressao deVolta = conv(P, Base.INTEIRO, conv(P, Base.REAL, num(16777217)));

        assertEquals(Basico.REAL, sessao.tipoDe(exato));
        sessao.tipoDe(perde);
        sessao.tipoDe(empatePar);
        sessao.tipoDe(deVolta);

        assertEquals(Optional.of(new ValorConstante.Real(1f)), valor(sessao, exato));
        assertEquals(Optional.of(new ValorConstante.Real(16777216f)), valor(sessao, perde));
        assertEquals(Optional.of(new ValorConstante.Real(16777220f)), valor(sessao, empatePar));
        assertEquals(Optional.of(inteiro(16777216, CANAT)), valor(sessao, deVolta));
    }

    @Test
    void conversaoParaOMesmoTipoNumericoPreservaOValor() {
        Sessao sessao = cenario.sessao();
        Expressao inteiro = conv(P, Base.INTEIRO, num(7));
        Expressao real = conv(P, Base.REAL, real("2.5"));

        sessao.tipoDe(inteiro);
        sessao.tipoDe(real);

        assertEquals(Optional.of(inteiro(7, CANAT)), valor(sessao, inteiro));
        assertEquals(Optional.of(new ValorConstante.Real(2.5f)), valor(sessao, real));
    }

    @Test
    void operandoNaoConstanteDaTipoSemValorENenhumErro() {
        Simbolo r = cenario.variavel("r", Basico.REAL);
        Nome uso = cenario.uso(r);
        Sessao sessao = cenario.sessao();
        Expressao conversao = conv(P, Base.BYTE, uso);

        assertEquals(CANAT_MIN, sessao.tipoDe(conversao));
        assertTrue(valor(sessao, conversao).isEmpty());
        assertTrue(sessao.resultado().semErros());
    }

    @Test
    void soExistemConversoesNumericas() {
        Simbolo vetor = cenario.variavel("v", new Vetor(CANAT, 2));
        Nome uso = cenario.uso(vetor);
        Sessao sessao = cenario.sessao();

        sessao.tipoDe(conv(em(1, 1), Base.INTEIRO, logico(true)));
        sessao.tipoDe(conv(em(2, 1), Base.BYTE, texto("\"a\"")));
        sessao.tipoDe(conv(em(3, 1), Base.REAL, nivel(true)));
        sessao.tipoDe(conv(em(4, 1), Base.INTEIRO, duracao(P, "1", "2")));
        sessao.tipoDe(conv(em(5, 1), Base.INTEIRO, uso));

        assertEquals(List.of("Conversão incompatível: né_lambë para canat",
                "Conversão incompatível: lambë para canat_min",
                "Conversão incompatível: duimë_dammë para duinë",
                "Conversão incompatível: lúmë para canat",
                "Conversão incompatível: [canat; 2] para canat"), mensagens(sessao));
        assertEquals(List.of(em(1, 1), em(2, 1), em(3, 1), em(4, 1), em(5, 1)), posicoes(sessao));
    }

    @Test
    void larguraInvalidaNoDestinoDaConversaoEReportadaUmaVez() {
        Sessao sessao = cenario.sessao();

        TipoSemantico tipo = sessao.tipoDe(conv(em(2, 3), Base.INTEIRO, em(2, 9), "7", num(1)));

        assertEquals(Basico.ERRO, tipo);
        assertEquals(List.of("Largura inválida: 7"), mensagens(sessao));
        assertEquals(List.of(em(2, 9)), posicoes(sessao));
    }

    // ---- lúmë(n, d) ----

    @Test
    void duracaoEMilesimosDeSegundoInteiros() {
        Sessao sessao = cenario.sessao();
        Expressao meioSegundo = duracao(P, "1", "2");
        Expressao zero = duracao(P, "0", "5");
        Expressao umOitavo = duracao(P, "1", "8");
        Expressao maxima = duracao(P, "4294967295", "1000");

        assertEquals(Basico.DURACAO, sessao.tipoDe(meioSegundo));
        sessao.tipoDe(zero);
        sessao.tipoDe(umOitavo);
        sessao.tipoDe(maxima);

        assertEquals(Optional.of(new ValorConstante.Duracao(500)), valor(sessao, meioSegundo));
        assertEquals(Optional.of(new ValorConstante.Duracao(0)), valor(sessao, zero));
        assertEquals(Optional.of(new ValorConstante.Duracao(125)), valor(sessao, umOitavo));
        assertEquals(Optional.of(new ValorConstante.Duracao(4294967295L)), valor(sessao, maxima));
        assertTrue(sessao.resultado().semErros());
    }

    @Test
    void duracaoNaoInteiraEInvalida() {
        // e23: ela lúmë_dammë lúmë(1, 3);
        Sessao sessao = cenario.sessao();

        TipoSemantico tipo = sessao.tipoDe(duracao(em(8, 20), "1", "3"));

        assertEquals(Basico.ERRO, tipo);
        assertEquals(List.of("Duração inválida: lúmë(1, 3)"), mensagens(sessao));
        assertEquals(em(8, 20), sessao.resultado().problemas().get(0).posicao());
    }

    @Test
    void outrasDuracoesInvalidas() {
        Sessao sessao = cenario.sessao();

        sessao.tipoDe(duracao(em(1, 1), "1", "0"));
        sessao.tipoDe(duracao(em(2, 1), "1", "16"));
        sessao.tipoDe(duracao(em(3, 1), "4294967296", "1000"));
        sessao.tipoDe(duracao(em(4, 1), "99999999999999999999", "1"));

        assertEquals(List.of("Duração inválida: lúmë(1, 0)", "Duração inválida: lúmë(1, 16)",
                "Duração inválida: lúmë(4294967296, 1000)",
                "Duração inválida: lúmë(99999999999999999999, 1)"), mensagens(sessao));
        assertEquals(List.of(em(1, 1), em(2, 1), em(3, 1), em(4, 1)), posicoes(sessao));
    }

    @Test
    void somaESubtracaoDeDuracoesSaoVerificadas() {
        Sessao sessao = cenario.sessao();
        Expressao soma = Cenario.bin(P, Binaria.Operador.SOMA, duracao(P, "1", "2"), duracao(P, "1", "2"));
        Expressao menor = Cenario.bin(P, Binaria.Operador.MENOR, duracao(P, "1", "2"), duracao(P, "1", "1"));

        sessao.tipoDe(soma);
        sessao.tipoDe(menor);
        sessao.tipoDe(Cenario.bin(em(3, 1), Binaria.Operador.SUBTRACAO, duracao(P, "1", "2"), duracao(P, "1", "1")));
        sessao.tipoDe(Cenario.bin(em(4, 1), Binaria.Operador.SOMA, duracao(P, "4294967295", "1000"),
                duracao(P, "1", "1000")));

        assertEquals(Optional.of(new ValorConstante.Duracao(1000)), valor(sessao, soma));
        assertEquals(Optional.of(new ValorConstante.Logico(true)), valor(sessao, menor));
        assertEquals(List.of("Valor fora da faixa de lúmë: -500", "Valor fora da faixa de lúmë: 4294967296"),
                mensagens(sessao));
        assertEquals(List.of(operadorDe(em(3, 1)), operadorDe(em(4, 1))), posicoes(sessao));
    }

    // ---- operações por bit: resultados ----

    @Test
    void operacoesPorBitComOsExemplosDoEnunciado() {
        Sessao sessao = cenario.sessao();
        Expressao e = bits(E_BIT, "8", num(P, "0b00001100"), num(P, "0b00001010"));
        Expressao ou = bits(OU_BIT, "8", num(P, "0b00001100"), num(P, "0b00001010"));
        Expressao xou = bits(XOU_BIT, "8", num(P, "0b00001100"), num(P, "0b00001010"));
        Expressao complemento = complemento("8", num(15));
        Expressao esquerda = bits(DESLOCA_ESQUERDA, "8", num(P, "0b00000011"), num(1));
        Expressao direita = bits(DESLOCA_DIREITA, "8", num(P, "0b00001010"), num(1));
        Expressao direita7 = bits(DESLOCA_DIREITA, "8", num(128), num(7));

        for (Expressao x : List.of(e, ou, xou, complemento, esquerda, direita, direita7)) {
            assertEquals(CANAT_MIN, sessao.tipoDe(x));
        }

        assertEquals(Optional.of(inteiro(8, CANAT_MIN)), valor(sessao, e));
        assertEquals(Optional.of(inteiro(14, CANAT_MIN)), valor(sessao, ou));
        assertEquals(Optional.of(inteiro(6, CANAT_MIN)), valor(sessao, xou));
        assertEquals(Optional.of(inteiro(240, CANAT_MIN)), valor(sessao, complemento));
        assertEquals(Optional.of(inteiro(6, CANAT_MIN)), valor(sessao, esquerda));
        assertEquals(Optional.of(inteiro(5, CANAT_MIN)), valor(sessao, direita));
        assertEquals(Optional.of(inteiro(1, CANAT_MIN)), valor(sessao, direita7));
        assertTrue(sessao.resultado().semErros());
    }

    @Test
    void largurasDe16E32BitsDaoCanatMinDaMesmaLargura() {
        Sessao sessao = cenario.sessao();
        TipoInteiro uint32 = new TipoInteiro(false, 32);
        Expressao complemento16 = complemento("16", num(0));
        Expressao complemento32 = complemento("32", num(0));
        Expressao esquerda16 = bits(DESLOCA_ESQUERDA, "16", num(1), num(15));
        Expressao esquerda32 = bits(DESLOCA_ESQUERDA, "32", num(1), num(31));
        Expressao direita32 = bits(DESLOCA_DIREITA, "32", num(P, "4294967295"), num(31));

        assertEquals(CANAT_MIN_16, sessao.tipoDe(complemento16));
        assertEquals(uint32, sessao.tipoDe(complemento32));
        sessao.tipoDe(esquerda16);
        sessao.tipoDe(esquerda32);
        sessao.tipoDe(direita32);

        assertEquals(Optional.of(inteiro(65535, CANAT_MIN_16)), valor(sessao, complemento16));
        assertEquals(Optional.of(inteiro(4294967295L, uint32)), valor(sessao, complemento32));
        assertEquals(Optional.of(inteiro(32768, CANAT_MIN_16)), valor(sessao, esquerda16));
        assertEquals(Optional.of(inteiro(2147483648L, uint32)), valor(sessao, esquerda32));
        assertEquals(Optional.of(inteiro(1, uint32)), valor(sessao, direita32));
        assertTrue(sessao.resultado().semErros());
    }

    // ---- operações por bit: erros ----

    @Test
    void deslocamentoQuePerdeBitsEContagemForaDoIntervaloSaoErrosDiferentes() {
        // e32: þarma_min<8>(128, 1) e forma_min<8>(1, 8)
        Sessao sessao = cenario.sessao();
        Expressao perde = bits(em(8, 19), DESLOCA_ESQUERDA, em(8, 29), "8", num(128), num(1));
        Expressao contagem = bits(em(9, 19), DESLOCA_DIREITA, em(9, 29), "8", num(1), num(em(9, 35), "8"));

        assertEquals(Basico.ERRO, sessao.tipoDe(perde));
        assertEquals(Basico.ERRO, sessao.tipoDe(contagem));

        assertEquals(List.of("Valor fora da faixa de canat_min: 256",
                "Deslocamento fora do intervalo 0 a 7: 8"), mensagens(sessao));
        assertEquals(em(8, 19), sessao.resultado().problemas().get(0).posicao());
        assertEquals(em(9, 35), sessao.resultado().problemas().get(1).posicao());
    }

    @Test
    void limitesDaContagemPorLargura() {
        Sessao sessao = cenario.sessao();

        sessao.tipoDe(bits(em(1, 1), DESLOCA_ESQUERDA, em(1, 1), "16", num(1), num(em(1, 30), "16")));
        sessao.tipoDe(bits(em(2, 1), DESLOCA_DIREITA, em(2, 1), "32", num(1), num(em(2, 30), "32")));
        sessao.tipoDe(bits(em(3, 1), DESLOCA_ESQUERDA, em(3, 1), "32", num(2), num(em(3, 30), "31")));
        sessao.tipoDe(bits(em(4, 1), DESLOCA_DIREITA, em(4, 1), "8", num(1), Cenario.menos(em(4, 30), num(1))));

        assertEquals(List.of("Deslocamento fora do intervalo 0 a 15: 16",
                "Deslocamento fora do intervalo 0 a 31: 32",
                "Valor fora da faixa de canat_min<32>: 4294967296",
                "Deslocamento fora do intervalo 0 a 7: -1"), mensagens(sessao));
    }

    @Test
    void contagemConstanteInvalidaValeMesmoComODadoDesconhecido() {
        Simbolo x = cenario.variavel("x", CANAT_MIN);
        Nome uso = cenario.uso(x);
        Sessao sessao = cenario.sessao();

        sessao.tipoDe(bits(DESLOCA_DIREITA, "8", uso, num(8)));

        assertEquals(List.of("Deslocamento fora do intervalo 0 a 7: 8"), mensagens(sessao));
    }

    @Test
    void contagemNaoConstanteAceitaQualquerInteiroEFicaParaAExecucao() {
        Simbolo n = cenario.variavel("n", new TipoInteiro(false, 16));
        Simbolo m = cenario.variavel("m", CANAT);
        Nome usoN = cenario.uso(n);
        Nome usoM = cenario.uso(m);
        Sessao sessao = cenario.sessao();
        Expressao primeira = bits(DESLOCA_ESQUERDA, "8", num(1), usoN);
        Expressao segunda = bits(DESLOCA_DIREITA, "8", num(1), usoM);

        assertEquals(CANAT_MIN, sessao.tipoDe(primeira));
        assertEquals(CANAT_MIN, sessao.tipoDe(segunda));

        assertTrue(valor(sessao, primeira).isEmpty());
        assertTrue(sessao.resultado().semErros());
    }

    @Test
    void contagemDeslocamentoPrecisaSerInteira() {
        Simbolo x = cenario.variavel("x", CANAT_MIN);
        Nome uso = cenario.uso(x);
        Sessao sessao = cenario.sessao();

        sessao.tipoDe(bits(DESLOCA_DIREITA, "8", uso, Cenario.real(em(1, 20), "1.5")));

        assertEquals(List.of("Contagem de deslocamento deve ser inteira: duinë"), mensagens(sessao));
        assertEquals(List.of(em(1, 20)), posicoes(sessao));
    }

    @Test
    void dadosTemDeSerCanatMinDaLarguraDaOperacao() {
        Simbolo comSinal = cenario.variavel("a", CANAT);
        Simbolo outraLargura = cenario.variavel("b", CANAT_MIN_16);
        Simbolo certo = cenario.variavel("c", CANAT_MIN);
        Nome a = cenario.uso(comSinal);
        Nome b = cenario.uso(outraLargura);
        Nome c = cenario.uso(certo);
        Sessao sessao = cenario.sessao();
        Expressao valido = bits(E_BIT, "8", c, num(1));

        sessao.tipoDe(bits(em(1, 1), E_BIT, em(1, 1), "8", a, num(1)));
        sessao.tipoDe(bits(em(2, 1), OU_BIT, em(2, 1), "8", num(1), b));
        sessao.tipoDe(valido);

        assertEquals(List.of("Tipos incompatíveis: esperado canat_min recebido canat",
                "Tipos incompatíveis: esperado canat_min recebido canat_min<16>"), mensagens(sessao));
        assertEquals(CANAT_MIN, sessao.resultado().tipoDe(valido).orElseThrow());
        assertTrue(valor(sessao, valido).isEmpty());
    }

    @Test
    void literalDeDadoForaDaLarguraEErro() {
        Sessao sessao = cenario.sessao();

        sessao.tipoDe(bits(E_BIT, "8", num(em(1, 12), "256"), num(1)));

        assertEquals(List.of("Valor fora da faixa de canat_min: 256"), mensagens(sessao));
        assertEquals(em(1, 12), sessao.resultado().problemas().get(0).posicao());
    }

    @Test
    void larguraDiferenteDe8Ou16Ou32EErroEOsOperandosContinuamSendoTipados() {
        Sessao sessao = cenario.sessao();

        TipoSemantico tipo = sessao.tipoDe(
                bits(em(1, 1), E_BIT, em(1, 12), "7", num(1), num(em(1, 20), "99999999999")));

        assertEquals(Basico.ERRO, tipo);
        assertEquals(List.of("Largura inválida: 7", "Valor fora da faixa de canat: 99999999999"), mensagens(sessao));
        assertEquals(em(1, 12), sessao.resultado().problemas().get(0).posicao());
    }
}
