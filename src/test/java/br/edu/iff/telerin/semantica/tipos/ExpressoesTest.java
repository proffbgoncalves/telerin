package br.edu.iff.telerin.semantica.tipos;

import static br.edu.iff.telerin.ast.Ast.P;
import static br.edu.iff.telerin.ast.Ast.bin;
import static br.edu.iff.telerin.ast.Ast.em;
import static br.edu.iff.telerin.ast.Ast.logico;
import static br.edu.iff.telerin.ast.Ast.nivel;
import static br.edu.iff.telerin.ast.Ast.num;
import static br.edu.iff.telerin.ast.Ast.real;
import static br.edu.iff.telerin.ast.Ast.texto;
import static br.edu.iff.telerin.semantica.tipos.Cenario.mensagens;
import static br.edu.iff.telerin.semantica.tipos.Cenario.menos;
import static br.edu.iff.telerin.semantica.tipos.Cenario.nao;
import static br.edu.iff.telerin.semantica.tipos.Cenario.operadorDe;
import static br.edu.iff.telerin.semantica.tipos.Cenario.posicoes;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.ast.Binaria.Operador;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.ast.Leitura;
import br.edu.iff.telerin.ast.Literal;
import br.edu.iff.telerin.ast.Nome;
import br.edu.iff.telerin.semantica.Diagnostico;
import br.edu.iff.telerin.semantica.simbolo.Simbolo;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.Capacidade;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipo.TipoRecurso;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import br.edu.iff.telerin.semantica.tipo.Vetor;
import br.edu.iff.telerin.semantica.tipos.VerificadorTipos.Sessao;
import java.util.List;
import org.junit.jupiter.api.Test;

// Literais, nomes e operadores unários e binários sem promoção (seção 22.3). Os nós de uso são
// criados antes de pedir a sessão ao cenário (o ResultadoNomes copia os vínculos ao nascer).
class ExpressoesTest {

    private static final TipoInteiro CANAT = TipoInteiro.CANAT;
    private static final TipoInteiro CANAT_MIN = TipoInteiro.CANAT_MIN;
    private static final TipoInteiro CANAT_8 = new TipoInteiro(true, 8);
    private static final TipoInteiro CANAT_16 = new TipoInteiro(true, 16);

    private final Cenario cenario = new Cenario();

    private static Contexto contexto(TipoSemantico tipo) {
        return Contexto.de(tipo);
    }

    private static Diagnostico unico(Sessao sessao) {
        List<Diagnostico> problemas = sessao.resultado().problemas();
        assertEquals(1, problemas.size(), problemas.toString());
        return problemas.get(0);
    }

    // ---- literais ----

    @Test
    void numeralSemContextoViraCanat() {
        Sessao sessao = cenario.sessao();
        Literal literal = num(7);

        assertEquals(CANAT, sessao.tipoDe(literal));
        assertEquals(CANAT, sessao.resultado().tipoDe(literal).orElseThrow());
    }

    @Test
    void numeralAdotaOTipoInteiroDoContexto() {
        Sessao sessao = cenario.sessao();

        assertEquals(CANAT_MIN, sessao.tipoDe(num(7), contexto(CANAT_MIN)));
        assertEquals(CANAT_8, sessao.tipoDe(num(7), contexto(CANAT_8)));
        assertEquals(new TipoInteiro(false, 16), sessao.tipoDe(num(7), contexto(new TipoInteiro(false, 16))));
        assertEquals(new TipoInteiro(false, 32), sessao.tipoDe(num(7), contexto(new TipoInteiro(false, 32))));
        assertTrue(sessao.resultado().semErros());
    }

    @Test
    void contextoQueNaoEInteiroNaoMudaONumeral() {
        // o contexto não transforma inteiros em duinë (nem em qualquer outro tipo)
        Sessao sessao = cenario.sessao();

        assertEquals(CANAT, sessao.tipoDe(num(1), contexto(Basico.REAL)));
        assertEquals(CANAT, sessao.tipoDe(num(1), contexto(Basico.LOGICO)));
        assertEquals(CANAT, sessao.tipoDe(num(1), contexto(new Vetor(CANAT_MIN, 2))));
        assertTrue(sessao.resultado().semErros());
    }

    @Test
    void contextoComErroEquivaleANenhum() {
        Sessao sessao = cenario.sessao();

        assertEquals(CANAT, sessao.tipoDe(num(1), contexto(Basico.ERRO)));
        assertTrue(sessao.resultado().semErros());
    }

    @Test
    void literaisDosOutrosTipos() {
        Sessao sessao = cenario.sessao();

        assertEquals(Basico.REAL, sessao.tipoDe(real("2.5")));
        assertEquals(Basico.TEXTO, sessao.tipoDe(texto("\"Ola\"")));
        assertEquals(Basico.LOGICO, sessao.tipoDe(logico(true)));
        assertEquals(Basico.LOGICO, sessao.tipoDe(logico(false)));
        assertEquals(Basico.NIVEL, sessao.tipoDe(nivel(true)));
        assertEquals(Basico.NIVEL, sessao.tipoDe(nivel(false)));
        assertTrue(sessao.resultado().semErros());
    }

    @Test
    void literalNaoCabendoNaFaixaDoContextoDaErroNoLiteral() {
        // e07: canat_min valor = 256;
        Sessao sessao = cenario.sessao();

        TipoSemantico tipo = sessao.tipoDe(num(em(8, 23), "256"), contexto(CANAT_MIN));

        assertEquals(Basico.ERRO, tipo);
        Diagnostico problema = unico(sessao);
        assertEquals("Valor fora da faixa de canat_min: 256", problema.mensagem());
        assertEquals(em(8, 23), problema.posicao());
    }

    @Test
    void numeralGrandeDemaisSemContextoEForaDaFaixaDeCanat() {
        Sessao sessao = cenario.sessao();

        sessao.tipoDe(num(P, "2147483648"));
        sessao.tipoDe(num(em(2, 1), "99999999999999999999999"));

        assertEquals(List.of("Valor fora da faixa de canat: 2147483648",
                "Valor fora da faixa de canat: 99999999999999999999999"), mensagens(sessao));
    }

    // ---- nomes ----

    @Test
    void nomeTemOTipoDoSimboloLigadoPelaPassadaDeNomes() {
        Simbolo x = cenario.variavel("x", CANAT_16);
        Nome uso = cenario.uso(x);
        Sessao sessao = cenario.sessao();

        assertEquals(CANAT_16, sessao.tipoDe(uso));
        assertTrue(sessao.resultado().semErros());
    }

    @Test
    void nomeSemVinculoEBugDeQuemMontouAAst() {
        Sessao sessao = cenario.sessao();

        assertThrows(IllegalStateException.class, () -> sessao.tipoDe(new Nome(em(3, 4), "fantasma")));
    }

    @Test
    void nomeDeFuncaoNaoEValor() {
        Simbolo f = cenario.funcao("f", CANAT);
        Nome uso = cenario.uso(em(2, 5), f);
        Sessao sessao = cenario.sessao();

        TipoSemantico tipo = sessao.tipoDe(uso);

        assertEquals(Basico.ERRO, tipo);
        Diagnostico problema = unico(sessao);
        assertEquals("Identificador não representa valor: f", problema.mensagem());
        assertEquals(em(2, 5), problema.posicao());
    }

    @Test
    void simboloComTipoErroNaoGeraNovaMensagem() {
        Simbolo ruim = cenario.variavel("ruim", Basico.ERRO);
        Nome uso = cenario.uso(ruim);
        Sessao sessao = cenario.sessao();

        assertEquals(Basico.ERRO, sessao.tipoDe(uso));
        assertTrue(sessao.resultado().semErros());
    }

    @Test
    void recursoTemTipoDeRecursoEServeSoComoArgumento() {
        Simbolo led = cenario.recurso("led", Capacidade.SAIDA_DIGITAL);
        Nome puro = cenario.uso(led);
        Nome somado = cenario.uso(led);
        Sessao sessao = cenario.sessao();

        TipoSemantico tipo = sessao.tipoDe(puro);
        sessao.tipoDe(bin(Operador.SOMA, somado, num(1)));

        assertEquals(new TipoRecurso(Capacidade.SAIDA_DIGITAL), tipo);
        assertEquals(List.of("Operador + incompatível com leper_car e canat"), mensagens(sessao));
    }

    @Test
    void usosDoMesmoNomeSaoNosDiferentes() {
        // dois usos de x são iguais por conteúdo, mas são pontos diferentes do programa
        Simbolo x = cenario.variavel("x", CANAT_MIN);
        Nome primeiro = cenario.uso(x);
        Nome segundo = cenario.uso(x);
        Sessao sessao = cenario.sessao();

        sessao.tipoDe(primeiro);
        sessao.tipoDe(segundo);

        assertEquals(2, sessao.resultado().tipos().size());
    }

    // ---- tipagem única ----

    @Test
    void tipaCadaExpressaoUmaVezSoSemRepetirMensagens() {
        Sessao sessao = cenario.sessao();
        Literal grande = num(em(1, 1), "300");

        sessao.tipoDe(grande, contexto(CANAT_MIN));
        sessao.tipoDe(grande, contexto(CANAT_MIN));

        assertEquals(1, mensagens(sessao).size());
    }

    @Test
    void literaisIguaisPorConteudoSaoTipadosCadaUmComSeuContexto() {
        Sessao sessao = cenario.sessao();
        Literal primeiro = num(1);
        Literal segundo = num(1);

        sessao.tipoDe(primeiro, contexto(CANAT_MIN));
        sessao.tipoDe(segundo, contexto(CANAT_8));

        assertEquals(CANAT_MIN, sessao.resultado().tipoDe(primeiro).orElseThrow());
        assertEquals(CANAT_8, sessao.resultado().tipoDe(segundo).orElseThrow());
    }

    // ---- unária ----

    @Test
    void negacaoAritmeticaDeInteiroEDuine() {
        Simbolo n = cenario.variavel("n", CANAT_16);
        Simbolo d = cenario.variavel("d", Basico.REAL);
        Nome usoN = cenario.uso(n);
        Nome usoD = cenario.uso(d);
        Sessao sessao = cenario.sessao();

        assertEquals(CANAT_16, sessao.tipoDe(menos(P, usoN)));
        assertEquals(Basico.REAL, sessao.tipoDe(menos(P, usoD)));
        assertTrue(sessao.resultado().semErros());
    }

    @Test
    void negacaoLogicaSoDeLogico() {
        Simbolo b = cenario.variavel("b", Basico.LOGICO);
        Simbolo n = cenario.variavel("n", CANAT);
        Nome usoB = cenario.uso(b);
        Nome usoN = cenario.uso(n);
        Sessao sessao = cenario.sessao();

        assertEquals(Basico.LOGICO, sessao.tipoDe(nao(usoB)));
        assertEquals(Basico.ERRO, sessao.tipoDe(nao(em(4, 2), usoN)));
        assertEquals(List.of("Operador abá incompatível com canat"), mensagens(sessao));
        assertEquals(List.of(em(4, 2)), posicoes(sessao));
    }

    @Test
    void menosNaoServeParaLogicoNivelNemDuracao() {
        Sessao sessao = cenario.sessao();

        sessao.tipoDe(menos(em(1, 1), logico(true)));
        sessao.tipoDe(menos(em(2, 1), nivel(true)));
        sessao.tipoDe(menos(em(3, 1), Cenario.duracao(P, "1", "2")));

        assertEquals(List.of("Operador - incompatível com né_lambë", "Operador - incompatível com duimë_dammë",
                "Operador - incompatível com lúmë"), mensagens(sessao));
        assertEquals(List.of(em(1, 1), em(2, 1), em(3, 1)), posicoes(sessao));
    }

    // ---- binária: sem promoção ----

    @Test
    void somaDeTiposIguaisTemOMesmoTipo() {
        Simbolo a = cenario.variavel("a", CANAT_16);
        Simbolo b = cenario.variavel("b", CANAT_16);
        Nome usoA = cenario.uso(a);
        Nome usoB = cenario.uso(b);
        Sessao sessao = cenario.sessao();

        assertEquals(CANAT_16, sessao.tipoDe(bin(Operador.SOMA, usoA, usoB)));
        assertTrue(sessao.resultado().semErros());
    }

    @Test
    void somaDeTiposDiferentesAgoraEErro() {
        Simbolo inteiro = cenario.variavel("i", CANAT);
        Simbolo pequeno = cenario.variavel("p", CANAT_MIN);
        Simbolo real = cenario.variavel("r", Basico.REAL);
        Nome a1 = cenario.uso(inteiro);
        Nome a2 = cenario.uso(pequeno);
        Nome b1 = cenario.uso(inteiro);
        Nome b2 = cenario.uso(real);
        Nome c1 = cenario.uso(real);
        Nome c2 = cenario.uso(inteiro);
        Sessao sessao = cenario.sessao();

        sessao.tipoDe(Cenario.bin(em(1, 1), Operador.SOMA, a1, a2));
        sessao.tipoDe(Cenario.bin(em(2, 1), Operador.SOMA, b1, b2));
        sessao.tipoDe(Cenario.bin(em(3, 1), Operador.SOMA, c1, c2));

        assertEquals(List.of("Operador + incompatível com canat e canat_min",
                "Operador + incompatível com canat e duinë",
                "Operador + incompatível com duinë e canat"), mensagens(sessao));
        assertEquals(List.of(operadorDe(em(1, 1)), operadorDe(em(2, 1)), operadorDe(em(3, 1))), posicoes(sessao));
    }

    @Test
    void inteiroMaisDuineEErroMesmoComNumeral() {
        // 1.5 + 2 já não vale: o numeral não vira duinë (seção 6.1.2)
        Sessao sessao = cenario.sessao();

        TipoSemantico tipo = sessao.tipoDe(bin(Operador.SOMA, real("1.5"), num(2)));

        assertEquals(Basico.ERRO, tipo);
        assertEquals(List.of("Operador + incompatível com duinë e canat"), mensagens(sessao));
    }

    @Test
    void larguraESinalDiferentesNaoSeSomam() {
        Simbolo oito = cenario.variavel("o", CANAT_8);
        Simbolo dezesseis = cenario.variavel("d", CANAT_16);
        Nome usoO = cenario.uso(oito);
        Nome usoD = cenario.uso(dezesseis);
        Sessao sessao = cenario.sessao();

        sessao.tipoDe(bin(Operador.SOMA, usoO, usoD));

        assertEquals(List.of("Operador + incompatível com canat<8> e canat<16>"), mensagens(sessao));
    }

    @Test
    void restoSoDeInteiros() {
        // e16: duinë valor = 5.0 % 2.0;
        Simbolo n = cenario.variavel("n", CANAT);
        Nome usoN = cenario.uso(n);
        Sessao sessao = cenario.sessao();

        // início da operação em 8:19, o operador % em 8:23 (arquivo e16)
        Expressao resto = Cenario.bin(em(8, 19), em(8, 23), Operador.RESTO, real("5.0"), real("2.0"));
        assertEquals(Basico.ERRO, sessao.tipoDe(resto));
        assertEquals(CANAT, sessao.tipoDe(bin(Operador.RESTO, usoN, num(2))));

        assertEquals(List.of("Operador % incompatível com duinë e duinë"), mensagens(sessao));
        assertEquals(em(8, 23), sessao.resultado().problemas().get(0).posicao());
    }

    @Test
    void duracoesSomamESubtraemMasNaoMultiplicam() {
        Simbolo a = cenario.variavel("a", Basico.DURACAO);
        Simbolo b = cenario.variavel("b", Basico.DURACAO);
        Nome a1 = cenario.uso(a);
        Nome b1 = cenario.uso(b);
        Nome a2 = cenario.uso(a);
        Nome b2 = cenario.uso(b);
        Nome a3 = cenario.uso(a);
        Nome b3 = cenario.uso(b);
        Nome a4 = cenario.uso(a);
        Sessao sessao = cenario.sessao();

        assertEquals(Basico.DURACAO, sessao.tipoDe(bin(Operador.SOMA, a1, b1)));
        assertEquals(Basico.DURACAO, sessao.tipoDe(bin(Operador.SUBTRACAO, a2, b2)));
        assertEquals(Basico.ERRO, sessao.tipoDe(Cenario.bin(em(1, 1), Operador.MULTIPLICACAO, a3, b3)));
        assertEquals(Basico.ERRO, sessao.tipoDe(Cenario.bin(em(2, 1), Operador.SOMA, a4, num(1))));

        assertEquals(List.of("Operador * incompatível com lúmë e lúmë",
                "Operador + incompatível com lúmë e canat"), mensagens(sessao));
        assertEquals(List.of(operadorDe(em(1, 1)), operadorDe(em(2, 1))), posicoes(sessao));
    }

    @Test
    void unicaAritmeticaDeInstanteESubtrairInstantes() {
        Simbolo inicio = cenario.variavel("inicio", Basico.INSTANTE);
        Simbolo duracao = cenario.variavel("d", Basico.DURACAO);
        Nome[] i = new Nome[9];
        for (int k = 0; k < i.length; k++) {
            i[k] = cenario.uso(inicio);
        }
        Nome d1 = cenario.uso(duracao);
        Nome d2 = cenario.uso(duracao);
        Sessao sessao = cenario.sessao();

        TipoSemantico diferenca = sessao.tipoDe(
                bin(Operador.SUBTRACAO, Cenario.leitura(Leitura.Tipo.RELOGIO), i[0]));
        TipoSemantico entreVariaveis = sessao.tipoDe(bin(Operador.SUBTRACAO, i[1], i[2]));
        sessao.tipoDe(Cenario.bin(em(2, 1), Operador.SOMA, i[3], i[4]));
        sessao.tipoDe(Cenario.bin(em(3, 1), Operador.SOMA, i[5], d1));
        sessao.tipoDe(Cenario.bin(em(4, 1), Operador.SUBTRACAO, i[6], d2));
        sessao.tipoDe(Cenario.bin(em(5, 1), Operador.MENOR, i[7], i[8]));

        assertEquals(Basico.DURACAO, diferenca);
        assertEquals(Basico.DURACAO, entreVariaveis);
        assertEquals(List.of("Operador + incompatível com lúmë<lúmë_min> e lúmë<lúmë_min>",
                "Operador + incompatível com lúmë<lúmë_min> e lúmë",
                "Operador - incompatível com lúmë<lúmë_min> e lúmë",
                "Operador < incompatível com lúmë<lúmë_min> e lúmë<lúmë_min>"), mensagens(sessao));
        assertEquals(List.of(operadorDe(em(2, 1)), operadorDe(em(3, 1)), operadorDe(em(4, 1)), operadorDe(em(5, 1))),
                posicoes(sessao));
    }

    @Test
    void instantesNaoSeComparamPorIgualdade() {
        Simbolo inicio = cenario.variavel("inicio", Basico.INSTANTE);
        Nome primeiro = cenario.uso(inicio);
        Nome segundo = cenario.uso(inicio);
        Sessao sessao = cenario.sessao();

        sessao.tipoDe(bin(Operador.IGUAL, primeiro, segundo));

        assertEquals(List.of("Operador == incompatível com lúmë<lúmë_min> e lúmë<lúmë_min>"), mensagens(sessao));
    }

    // ---- binária: comparações e lógicos ----

    @Test
    void comparacoesDeOrdemDaoLogico() {
        Simbolo i = cenario.variavel("i", CANAT_MIN);
        Simbolo r = cenario.variavel("r", Basico.REAL);
        Simbolo d = cenario.variavel("d", Basico.DURACAO);
        Nome i1 = cenario.uso(i);
        Nome i2 = cenario.uso(i);
        Nome r1 = cenario.uso(r);
        Nome r2 = cenario.uso(r);
        Nome d1 = cenario.uso(d);
        Nome d2 = cenario.uso(d);
        Sessao sessao = cenario.sessao();

        assertEquals(Basico.LOGICO, sessao.tipoDe(bin(Operador.MENOR, i1, i2)));
        assertEquals(Basico.LOGICO, sessao.tipoDe(bin(Operador.MAIOR_IGUAL, r1, r2)));
        assertEquals(Basico.LOGICO, sessao.tipoDe(bin(Operador.MENOR_IGUAL, d1, d2)));
        assertTrue(sessao.resultado().semErros());
    }
}
