package br.edu.iff.telerin.semantica.recursos;

import static br.edu.iff.telerin.ast.Ast.em;
import static br.edu.iff.telerin.semantica.recursos.Cenario.bloco;
import static br.edu.iff.telerin.semantica.recursos.Cenario.mensagens;
import static br.edu.iff.telerin.semantica.recursos.Cenario.programa;
import static br.edu.iff.telerin.semantica.recursos.Cenario.serial;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.ast.Ast;
import br.edu.iff.telerin.ast.Bloco;
import br.edu.iff.telerin.ast.Condicional;
import br.edu.iff.telerin.ast.Enquanto;
import br.edu.iff.telerin.ast.Funcao;
import br.edu.iff.telerin.ast.Impressao;
import br.edu.iff.telerin.ast.ItemBloco;
import br.edu.iff.telerin.ast.Leitura;
import br.edu.iff.telerin.ast.Programa;
import br.edu.iff.telerin.ast.TipoSimples.Base;
import br.edu.iff.telerin.ast.Variavel;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

// Serial (seções 10.2 e 22.5): quando é exigido, onde fica o minya_lambë e quais taxas valem.
class RegrasDeSerialTest {

    private static final String FALTA = "Operação serial exige minya_lambë como primeiro item de minya";
    private static final String PRIMEIRO = "minya_lambë deve ser o primeiro item de minya";
    private static final String FORA = "minya_lambë só é permitido como primeiro item de minya";

    private static List<String> verificar(Programa programa) {
        return mensagens(new Cenario().verificar(programa));
    }

    private static Programa comMinya(Bloco minya) {
        return programa(List.of(), List.of(), List.of(), minya, Ast.bloco());
    }

    private static Programa comVola(Bloco vola) {
        return programa(List.of(), List.of(), List.of(), bloco(1), vola);
    }

    private static Programa comFuncao(Bloco corpo, Bloco minya) {
        Funcao funcao = Ast.funcao(Ast.tipo(Base.VAZIO), "f", List.of(), corpo);
        return programa(List.of(), List.of(), List.of(funcao), minya, Ast.bloco());
    }

    private static Impressao imprime(Impressao.Modo modo) {
        return new Impressao(em(5, 5), modo, Ast.num(1));
    }

    private static Leitura leituraSerial() {
        return new Leitura(em(6, 20), Leitura.Tipo.SERIAL, Optional.empty());
    }

    // né_cava mapa han v cava {}
    private static Condicional lerSerial() {
        return new Condicional(em(6, 5), leituraSerial(), Optional.of(Ast.id("v")), Ast.bloco(), Optional.empty());
    }

    // canat x = 1;
    private static Variavel declaracaoLocal(int linha) {
        return new Variavel(em(linha, 5), Ast.tipo(Base.INTEIRO), Ast.id(em(linha, 11), "x"),
                Optional.of(Ast.num(1)));
    }

    // ---- quando a serial é exigida ----

    @Test
    void semOperacaoSerialNemMinyaLambeNadaEExigido() {
        assertTrue(verificar(comMinya(bloco(1)))
                .isEmpty());
    }

    @ParameterizedTest
    @EnumSource(Impressao.Modo.class)
    void qualquerImpressaoExigeMinyaLambe(Impressao.Modo modo) {
        assertEquals(List.of("1:7: " + FALTA), verificar(comVola(bloco(1, imprime(modo)))));
    }

    @Test
    void leituraSerialNumaCondicaoExigeMinyaLambe() {
        assertEquals(List.of("1:7: " + FALTA), verificar(comVola(bloco(1, lerSerial()))));
    }

    @Test
    void operacaoSerialEmFuncaoNuncaChamadaTambemExige() {
        assertEquals(List.of("1:7: " + FALTA), verificar(comFuncao(bloco(1, imprime(Impressao.Modo.IMPRIME)), bloco(1))));
    }

    @Test
    void minyaLambeDentroDeFuncaoSoGeraAMensagemDeForaDeLugar() {
        // Só o "fora de lugar": mover o minya_lambë para minya resolve também a falta, sem 2ª mensagem.
        assertEquals(List.of("4:5: " + FORA),
                verificar(comFuncao(bloco(3, serial(4, "9600")), bloco(1))));
    }

    @Test
    void leituraSerialNaCondicaoDeEnquantoEContada() {
        Programa programa = comVola(bloco(1, new Enquanto(em(2, 5), leituraSerial(), Ast.bloco())));

        assertEquals(List.of("1:7: " + FALTA), verificar(programa));
    }

    @Test
    void comMinyaLambeNoLugarCertoAsOperacoesEmFuncaoNaoChamadaPassam() {
        assertTrue(verificar(comFuncao(bloco(1, imprime(Impressao.Modo.IMPRIME_LINHA), lerSerial()),
                bloco(1, serial(2, "9600")))).isEmpty());
    }

    // ---- posição do minya_lambë ----

    @Test
    void minyaLambePrimeiroItemEAceito() {
        assertTrue(verificar(comMinya(bloco(1, serial(2, "9600"), declaracaoLocal(3)))).isEmpty());
    }

    @Test
    void declaracaoLocalAntesDoMinyaLambeERejeitadaE20() {
        assertEquals(List.of("4:5: " + PRIMEIRO),
                verificar(comMinya(bloco(1, declaracaoLocal(3), serial(4, "9600")))));
    }

    @Test
    void comandoAntesDoMinyaLambeTambemERejeitado() {
        assertEquals(List.of("4:5: " + PRIMEIRO),
                verificar(comMinya(bloco(1, imprime(Impressao.Modo.IMPRIME), serial(4, "9600")))));
    }

    @Test
    void segundoMinyaLambeERepeticao() {
        assertEquals(List.of("3:5: minya_lambë repetido: só um é permitido"),
                verificar(comMinya(bloco(1, serial(2, "9600"), serial(3, "9600")))));
    }

    @Test
    void doisForaDeLugarApontamUmPrimeiroEUmRepeticao() {
        assertEquals(List.of("3:5: " + PRIMEIRO, "4:5: minya_lambë repetido: só um é permitido"),
                verificar(comMinya(bloco(1, declaracaoLocal(2), serial(3, "9600"), serial(4, "9600")))));
    }

    @Test
    void minyaLambeEmBlocoAninhadoDeMinyaGeraSoAMensagemDeForaDeLugar() {
        Programa programa = comMinya(bloco(1, new Enquanto(em(2, 5), Ast.logico(true), bloco(3, serial(4, "9600")))));

        assertEquals(List.of("4:5: " + FORA), verificar(programa));
    }

    @Test
    void minyaLambeNaVolaGeraSoAMensagemDeForaDeLugar() {
        assertEquals(List.of("4:5: " + FORA), verificar(comVola(bloco(3, serial(4, "9600")))));
    }

    @Test
    void minyaLambeFaltandoSomenteComOperacaoSerial() {
        assertEquals(List.of("1:7: " + FALTA),
                verificar(comMinya(bloco(1, imprime(Impressao.Modo.IMPRIME)))));
        assertTrue(verificar(comMinya(bloco(1, declaracaoLocal(2)))).isEmpty());
    }

    // ---- taxa ----

    @ParameterizedTest
    @ValueSource(strings = {"9600", "19200", "38400", "57600", "115200", "0x2580", "0b10010110000000"})
    void taxasAceitasEmQualquerBase(String taxa) {
        assertTrue(verificar(comMinya(bloco(1, serial(2, taxa)))).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "1200", "9601", "230400", "99999999999"})
    void taxasForaDoConjuntoSaoRejeitadasNaTaxa(String taxa) {
        assertEquals(List.of("2:18: Taxa serial inválida: " + taxa
                        + " (use 9600, 19200, 38400, 57600 ou 115200)"),
                verificar(comMinya(bloco(1, serial(2, taxa)))));
    }

    @Test
    void taxaInvalidaEPosicaoErradaSaoDoisErros() {
        assertEquals(List.of(
                        "3:5: " + PRIMEIRO,
                        "3:18: Taxa serial inválida: 1200 (use 9600, 19200, 38400, 57600 ou 115200)"),
                verificar(comMinya(bloco(1, declaracaoLocal(2), serial(3, "1200")))));
    }

    // ---- detecção ----

    @Test
    void usaSerialConferePorTodoOArquivo() {
        assertFalse(RegrasDeSerial.usaSerial(comMinya(bloco(1, declaracaoLocal(2)))));
        assertTrue(RegrasDeSerial.usaSerial(comMinya(bloco(1, serial(2, "9600")))));
        assertTrue(RegrasDeSerial.usaSerial(comFuncao(bloco(1, imprime(Impressao.Modo.ESCREVE_BYTE)), bloco(1))));
        assertTrue(RegrasDeSerial.usaSerial(comVola(bloco(1, lerSerial()))));
    }

    @Test
    void leituraDeRelogioNaoEOperacaoSerial() {
        ItemBloco relogio = Ast.var(Ast.tipo(Base.INSTANTE), "t",
                new Leitura(em(2, 5), Leitura.Tipo.RELOGIO, Optional.empty()));

        assertFalse(RegrasDeSerial.usaSerial(comMinya(bloco(1, relogio))));
    }
}
