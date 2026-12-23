package br.edu.iff.telerin.semantica.tipos;

import static br.edu.iff.telerin.ast.Ast.P;
import static br.edu.iff.telerin.ast.Ast.bin;
import static br.edu.iff.telerin.ast.Ast.em;
import static br.edu.iff.telerin.ast.Ast.num;
import static br.edu.iff.telerin.semantica.tipos.Cenario.mensagens;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.ast.AcessoVetor;
import br.edu.iff.telerin.ast.Binaria.Operador;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.ast.OperacaoBits;
import br.edu.iff.telerin.semantica.constantes.ValorConstante;
import br.edu.iff.telerin.semantica.simbolo.Simbolo;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import br.edu.iff.telerin.semantica.tipo.Vetor;
import br.edu.iff.telerin.semantica.tipos.VerificadorTipos.Sessao;
import java.math.BigInteger;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

// Entradas grandes: cadeias longas de operadores e literais gigantes (que não podem ir inteiros
// para as mensagens de erro).
class EntradasGrandesTest {

    private static final TipoInteiro CANAT = TipoInteiro.CANAT;
    private static final TipoInteiro CANAT_MIN = TipoInteiro.CANAT_MIN;

    private final Cenario cenario = new Cenario();

    // "1234567890" repetido: 5000 dígitos
    private static String digitosGigantes() {
        return "1234567890".repeat(500);
    }

    private static Expressao cadeiaDeSomas(int operandos) {
        Expressao cadeia = num(1);
        for (int i = 1; i < operandos; i++) {
            cadeia = bin(Operador.SOMA, cadeia, num(1));
        }
        return cadeia;
    }

    // ---- cadeias longas ----

    @Test
    void cadeiaDeSeiscentosNumeraisTipaCalculaESoma() {
        Sessao sessao = cenario.sessao();
        Expressao cadeia = cadeiaDeSomas(600);

        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> sessao.tipoDe(cadeia));

        assertEquals(Optional.of(new ValorConstante.Inteiro(BigInteger.valueOf(600), CANAT)),
                sessao.valorConstante(cadeia));
        assertTrue(sessao.resultado().semErros());
    }

    @Test
    void cadeiaLongaAdotaOContextoDeFora() {
        Sessao sessao = cenario.sessao();
        Expressao cabe = cadeiaDeSomas(255);

        assertEquals(CANAT_MIN, sessao.exigir(cabe, CANAT_MIN));
        assertEquals(Optional.of(new ValorConstante.Inteiro(BigInteger.valueOf(255), CANAT_MIN)),
                sessao.valorConstante(cabe));
        assertTrue(sessao.resultado().semErros());
    }

    @Test
    void cadeiaLongaQueEstouraAFaixaReportaUmaVezNaOperacaoQueEstourou() {
        Sessao sessao = cenario.sessao();

        sessao.exigir(cadeiaDeSomas(300), CANAT_MIN);

        // só a 256ª soma estoura; as seguintes recebem ERRO e ficam quietas
        assertEquals(List.of("Valor fora da faixa de canat_min: 256"), mensagens(sessao));
    }

    @Test
    void cadeiaLongaDeNumeraisAdotaOTipoDoOperandoIrmao() {
        Simbolo x = cenario.variavel("x", CANAT_MIN);
        Expressao total = bin(Operador.SOMA, cenario.uso(x), cadeiaDeSomas(200));
        Sessao sessao = cenario.sessao();

        assertEquals(CANAT_MIN, sessao.tipoDe(total));
        // os 200 numerais adotam canat_min: o total deles (200) ainda cabe em 8 bits
        assertTrue(sessao.resultado().semErros());
    }

    // ---- literais gigantes ----

    @Test
    void literalGiganteApareceAbreviadoNaMensagem() {
        Sessao sessao = cenario.sessao();

        sessao.exigir(num(P, digitosGigantes()), CANAT_MIN);

        assertEquals(List.of("Valor fora da faixa de canat_min: 12345678901234567890…(5000 dígitos)"),
                mensagens(sessao));
    }

    @Test
    void literalNegadoGiganteTemOSinalNaMensagem() {
        Sessao sessao = cenario.sessao();

        sessao.exigir(Cenario.menos(em(1, 1), num(P, digitosGigantes())), CANAT);

        assertEquals(List.of("Valor fora da faixa de canat: -12345678901234567890…(5000 dígitos)"),
                mensagens(sessao));
    }

    @Test
    void literalRealGiganteApareceAbreviadoNaMensagem() {
        Sessao sessao = cenario.sessao();

        sessao.tipoDe(Cenario.real(P, "1" + "0".repeat(99_999) + ".0"));

        assertEquals(List.of("Valor fora da faixa de duinë: 10000000000000000000…(100002 caracteres)"),
                mensagens(sessao));
    }

    @Test
    void duracaoComNumeroGiganteApareceAbreviada() {
        Sessao sessao = cenario.sessao();

        sessao.tipoDe(Cenario.duracao(P, digitosGigantes(), "1"));

        assertEquals(List.of("Duração inválida: lúmë(12345678901234567890…(5000 dígitos), 1)"),
                mensagens(sessao));
    }

    @Test
    void indiceEContagemGigantesSaoRecusadosComoCanatAbreviado() {
        // o índice e a contagem são tipados como canat antes de qualquer outra regra
        Simbolo v = cenario.variavel("v", new Vetor(CANAT_MIN, 3));
        AcessoVetor acesso = new AcessoVetor(P, cenario.uso(v), num(em(1, 3), digitosGigantes()));
        Expressao deslocamento = Cenario.bits(em(2, 1), OperacaoBits.Operador.DESLOCA_DIREITA, em(2, 5), "8",
                num(1), num(em(2, 9), digitosGigantes()));
        Sessao sessao = cenario.sessao();

        sessao.tipoDe(acesso);
        sessao.tipoDe(deslocamento);

        assertEquals(List.of("Valor fora da faixa de canat: 12345678901234567890…(5000 dígitos)",
                "Valor fora da faixa de canat: 12345678901234567890…(5000 dígitos)"), mensagens(sessao));
    }

    @Test
    void larguraGiganteNaOperacaoPorBitApareceAbreviada() {
        Sessao sessao = cenario.sessao();

        TipoSemantico tipo = sessao.tipoDe(
                Cenario.bits(P, OperacaoBits.Operador.E_BIT, P, digitosGigantes(), num(1), num(1)));

        assertEquals(Basico.ERRO, tipo);
        assertEquals(List.of("Largura inválida: 12345678901234567890…(5000 dígitos)"), mensagens(sessao));
    }
}
