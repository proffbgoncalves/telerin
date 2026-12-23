package br.edu.iff.telerin.semantica.tipos;

import static br.edu.iff.telerin.ast.Ast.P;
import static br.edu.iff.telerin.ast.Ast.bin;
import static br.edu.iff.telerin.ast.Ast.em;
import static br.edu.iff.telerin.ast.Ast.logico;
import static br.edu.iff.telerin.ast.Ast.num;
import static br.edu.iff.telerin.ast.Ast.real;
import static br.edu.iff.telerin.semantica.tipos.Cenario.mensagens;
import static br.edu.iff.telerin.semantica.tipos.Cenario.nao;
import static br.edu.iff.telerin.semantica.tipos.Cenario.operadorDe;
import static br.edu.iff.telerin.semantica.tipos.Cenario.posicoes;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.ast.Binaria.Operador;
import br.edu.iff.telerin.ast.Chamada;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.ast.Literal;
import br.edu.iff.telerin.ast.Nome;
import br.edu.iff.telerin.ast.TipoSimples.Base;
import br.edu.iff.telerin.semantica.simbolo.Simbolo;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import br.edu.iff.telerin.semantica.tipos.VerificadorTipos.Sessao;
import java.util.List;
import org.junit.jupiter.api.Test;

// Como o numeral inteiro escolhe o tipo (seção 22.3), a compatibilidade com o destino e a
// ausência de mensagens em cascata.
class ContextoInteiroTest {

    private static final TipoInteiro CANAT = TipoInteiro.CANAT;
    private static final TipoInteiro CANAT_MIN = TipoInteiro.CANAT_MIN;
    private static final TipoInteiro CANAT_8 = new TipoInteiro(true, 8);
    private static final TipoInteiro CANAT_16 = new TipoInteiro(true, 16);

    private final Cenario cenario = new Cenario();

    // ---- o numeral adota o tipo ----

    @Test
    void numeralAdotaOTipoDoOutroOperandoJaTipado() {
        Simbolo x = cenario.variavel("x", CANAT_16);
        Nome primeiro = cenario.uso(x);
        Nome segundo = cenario.uso(x);
        Sessao sessao = cenario.sessao();
        Literal esquerda = num(1);
        Literal direita = num(2);

        assertEquals(CANAT_16, sessao.tipoDe(bin(Operador.SOMA, esquerda, primeiro)));
        assertEquals(CANAT_16, sessao.tipoDe(bin(Operador.SOMA, segundo, direita)));
        assertEquals(CANAT_16, sessao.resultado().tipoDe(esquerda).orElseThrow());
        assertEquals(CANAT_16, sessao.resultado().tipoDe(direita).orElseThrow());
        assertTrue(sessao.resultado().semErros());
    }

    @Test
    void numeralDoOutroLadoEmSubexpressaoTambemAdota() {
        // 1 + 2 * x: o numeral de fora adota o tipo de (2 * x), que adota o de x
        Simbolo x = cenario.variavel("x", CANAT_MIN);
        Nome uso = cenario.uso(x);
        Sessao sessao = cenario.sessao();
        Literal um = num(1);
        Literal dois = num(2);

        TipoSemantico tipo = sessao.tipoDe(bin(Operador.SOMA, um, bin(Operador.MULTIPLICACAO, dois, uso)));

        assertEquals(CANAT_MIN, tipo);
        assertEquals(CANAT_MIN, sessao.resultado().tipoDe(um).orElseThrow());
        assertEquals(CANAT_MIN, sessao.resultado().tipoDe(dois).orElseThrow());
    }

    @Test
    void numeralForaDaFaixaDoOutroOperandoEErro() {
        Simbolo x = cenario.variavel("x", CANAT_MIN);
        Nome uso = cenario.uso(x);
        Sessao sessao = cenario.sessao();

        sessao.tipoDe(bin(Operador.SOMA, uso, num(em(4, 9), "256")));

        assertEquals(List.of("Valor fora da faixa de canat_min: 256"), mensagens(sessao));
        assertEquals(em(4, 9), sessao.resultado().problemas().get(0).posicao());
    }

    @Test
    void doisNumeraisAdotamOContextoDeFora() {
        // canat_min x = 1 + 2;  calcula em 8 bits, sem sinal
        Sessao sessao = cenario.sessao();
        Literal um = num(1);
        Literal dois = num(2);

        TipoSemantico tipo = sessao.exigir(bin(Operador.SOMA, um, dois), CANAT_MIN);

        assertEquals(CANAT_MIN, tipo);
        assertEquals(CANAT_MIN, sessao.resultado().tipoDe(um).orElseThrow());
        assertEquals(CANAT_MIN, sessao.resultado().tipoDe(dois).orElseThrow());
        assertTrue(sessao.resultado().semErros());
    }

    @Test
    void doisNumeraisSemContextoFicamCanat() {
        Sessao sessao = cenario.sessao();

        assertEquals(CANAT, sessao.tipoDe(bin(Operador.SOMA, num(1), num(2))));
    }

    @Test
    void comparacaoNaoDaContextoInteiroAosOperandos() {
        // o resultado lógico não fornece contexto: 300 < 400 é em canat, mesmo com contexto canat_min
        Sessao sessao = cenario.sessao();
        Literal trezentos = num(300);

        TipoSemantico tipo = sessao.tipoDe(bin(Operador.MENOR, trezentos, num(400)), Contexto.de(CANAT_MIN));

        assertEquals(Basico.LOGICO, tipo);
        assertEquals(CANAT, sessao.resultado().tipoDe(trezentos).orElseThrow());
        assertTrue(sessao.resultado().semErros());
    }

    @Test
    void comparacaoComUmOperandoTipadoDaOTipoDele() {
        Simbolo x = cenario.variavel("x", CANAT_MIN);
        Nome uso = cenario.uso(x);
        Sessao sessao = cenario.sessao();

        sessao.tipoDe(bin(Operador.IGUAL, uso, num(em(2, 6), "300")));

        assertEquals(List.of("Valor fora da faixa de canat_min: 300"), mensagens(sessao));
    }

    @Test
    void numeralNaoSeAdaptaAoIrmaoQueNaoEInteiro() {
        // o irmão é duinë: o numeral fica canat e o operador rejeita; o contexto de fora não entra
        Simbolo r = cenario.variavel("r", Basico.REAL);
        Nome uso = cenario.uso(r);
        Sessao sessao = cenario.sessao();
        Literal um = num(1);

        sessao.tipoDe(Cenario.bin(em(6, 2), Operador.SOMA, uso, um), Contexto.de(CANAT_MIN));

        assertEquals(CANAT, sessao.resultado().tipoDe(um).orElseThrow());
        assertEquals(List.of("Operador + incompatível com duinë e canat"), mensagens(sessao));
        assertEquals(List.of(operadorDe(em(6, 2))), posicoes(sessao));
    }

    @Test
    void contextoNaoAtravessaConversao() {
        // canat_min(300): o 300 é canat (sem contexto), e é a conversão que acusa a faixa
        Sessao sessao = cenario.sessao();
        Literal trezentos = num(300);

        sessao.tipoDe(Cenario.conv(em(5, 3), Base.BYTE, trezentos), Contexto.de(CANAT_MIN));

        assertEquals(CANAT, sessao.resultado().tipoDe(trezentos).orElseThrow());
        assertEquals(List.of("Valor fora da faixa de canat_min: 300"), mensagens(sessao));
        assertEquals(em(5, 3), sessao.resultado().problemas().get(0).posicao());
    }

    // ---- compatibilidade com o destino ----

    @Test
    void conversaoImplicitaEntreInteirosNaoExiste() {
        // canat x = canat_min(1);  é incompatível sem conversão explícita
        Sessao sessao = cenario.sessao();

        TipoSemantico tipo = sessao.exigir(Cenario.conv(em(3, 15), Base.BYTE, num(1)), CANAT);

        assertEquals(Basico.ERRO, tipo);
        assertEquals(List.of("Tipos incompatíveis: esperado canat recebido canat_min"), mensagens(sessao));
        assertEquals(em(3, 15), sessao.resultado().problemas().get(0).posicao());
    }

    @Test
    void realEmDestinoInteiroEIncompativel() {
        // e15: canat_min valor = 1.5;
        Sessao sessao = cenario.sessao();

        TipoSemantico tipo = sessao.exigir(Cenario.real(em(8, 23), "1.5"), CANAT_MIN);

        assertEquals(Basico.ERRO, tipo);
        assertEquals(List.of("Tipos incompatíveis: esperado canat_min recebido duinë"), mensagens(sessao));
        assertEquals(em(8, 23), sessao.resultado().problemas().get(0).posicao());
    }

    @Test
    void logicoEmDestinoInteiroEIncompativel() {
        // e04: canat_min valor = né;
        Sessao sessao = cenario.sessao();

        sessao.exigir(logico(true), CANAT_MIN);

        assertEquals(List.of("Tipos incompatíveis: esperado canat_min recebido né_lambë"), mensagens(sessao));
    }

    @Test
    void numeralEmDestinoDuineEIncompativel() {
        Sessao sessao = cenario.sessao();

        sessao.exigir(num(1), Basico.REAL);

        assertEquals(List.of("Tipos incompatíveis: esperado duinë recebido canat"), mensagens(sessao));
    }

    @Test
    void tiposIguaisSaoCompativeisSemMensagem() {
        Simbolo x = cenario.variavel("x", CANAT_16);
        Nome uso = cenario.uso(x);
        Sessao sessao = cenario.sessao();

        assertEquals(CANAT_16, sessao.exigir(uso, CANAT_16));
        assertEquals(CANAT_MIN, sessao.exigir(num(5), CANAT_MIN));
        assertTrue(sessao.resultado().semErros());
    }

    @Test
    void compativelNaoReportaQuandoUmDosLadosJaEErro() {
        Sessao sessao = cenario.sessao();

        assertFalse(sessao.compativel(CANAT, Basico.ERRO, num(1)));
        assertFalse(sessao.compativel(Basico.ERRO, CANAT, num(1)));
        assertTrue(sessao.compativel(CANAT, CANAT, num(1)));
        assertTrue(sessao.resultado().semErros());
    }

    @Test
    void exigirComEsperadoErroNaoGeraMensagem() {
        Sessao sessao = cenario.sessao();

        assertEquals(Basico.ERRO, sessao.exigir(num(1), Basico.ERRO));
        assertTrue(sessao.resultado().semErros());
    }

    // ---- sem cascata ----

    @Test
    void filhoComErroSilenciaOPai() {
        // (1 / 0) + x: só a divisão é reportada; a soma recebe ERRO e não diz nada
        Simbolo x = cenario.variavel("x", CANAT);
        Nome uso = cenario.uso(x);
        Sessao sessao = cenario.sessao();

        TipoSemantico tipo = sessao.tipoDe(
                bin(Operador.SOMA, Cenario.bin(em(1, 2), Operador.DIVISAO, num(1), num(0)), uso));

        assertEquals(Basico.ERRO, tipo);
        assertEquals(List.of("Divisão por zero"), mensagens(sessao));
        assertEquals(List.of(operadorDe(em(1, 2))), posicoes(sessao));
    }

    @Test
    void erroSobeSemMensagensExtrasPorVariosNiveis() {
        Sessao sessao = cenario.sessao();
        Expressao esquerdo = Cenario.bin(em(1, 1), Operador.RESTO, real("1.0"), real("2.0"));
        Expressao direito = Cenario.bin(em(1, 9), Operador.RESTO, real("3.0"), real("4.0"));
        Expressao pai = nao(bin(Operador.MENOR, esquerdo, direito));
        Expressao avo = bin(Operador.E, pai, logico(true));

        assertEquals(Basico.ERRO, sessao.tipoDe(avo));
        // um % em cada lado da comparação: duas causas independentes, duas mensagens, e só elas
        assertEquals(List.of("Operador % incompatível com duinë e duinë",
                "Operador % incompatível com duinë e duinë"), mensagens(sessao));
        assertEquals(List.of(operadorDe(em(1, 1)), operadorDe(em(1, 9))), posicoes(sessao));
    }

    @Test
    void erroNosDoisFilhosReportaOsDoisEMaisNada() {
        Sessao sessao = cenario.sessao();

        sessao.tipoDe(bin(Operador.SOMA, num(em(1, 1), "99999999999"), num(em(1, 15), "88888888888")));

        assertEquals(List.of("Valor fora da faixa de canat: 99999999999",
                "Valor fora da faixa de canat: 88888888888"), mensagens(sessao));
    }

    @Test
    void erroDeArgumentoNaoGeraMensagemExtraNaChamada() {
        Simbolo f = cenario.funcao("f", CANAT, cenario.parametro("p", CANAT_MIN));
        Nome nomeDaFuncao = cenario.uso(f);
        Sessao sessao = cenario.sessao();
        Chamada chamada = new Chamada(P, nomeDaFuncao, List.of(num(em(1, 3), "256")));

        sessao.tipoDe(bin(Operador.SOMA, chamada, num(1)));

        assertEquals(List.of("Valor fora da faixa de canat_min: 256"), mensagens(sessao));
    }

    // ---- chamada (versão mínima) ----

    @Test
    void chamadaTemOTipoDeRetornoEOsArgumentosAdotamOTipoDoParametro() {
        Simbolo f = cenario.funcao("f", CANAT_16, cenario.parametro("a", CANAT_MIN), cenario.parametro("b", CANAT_8));
        Nome nomeDaFuncao = cenario.uso(f);
        Sessao sessao = cenario.sessao();
        Literal primeiro = num(200);
        Literal segundo = num(100);

        TipoSemantico tipo = sessao.tipoDe(new Chamada(P, nomeDaFuncao, List.of(primeiro, segundo)));

        assertEquals(CANAT_16, tipo);
        assertEquals(CANAT_MIN, sessao.resultado().tipoDe(primeiro).orElseThrow());
        assertEquals(CANAT_8, sessao.resultado().tipoDe(segundo).orElseThrow());
        assertTrue(sessao.resultado().semErros());
    }

    @Test
    void chamadaDeNomeQueNaoEChamavelEBloqueadaPorSalvaguarda() {
        Simbolo v = cenario.variavel("v", CANAT);
        Nome uso = cenario.uso(em(2, 2), v);
        Sessao sessao = cenario.sessao();

        TipoSemantico tipo = sessao.tipoDe(new Chamada(P, uso, List.of()));

        assertEquals(Basico.ERRO, tipo);
        assertEquals(List.of("Categoria inadequada para chamada: v"), mensagens(sessao));
        assertEquals(List.of(em(2, 2)), posicoes(sessao));
    }
}
