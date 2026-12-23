package br.edu.iff.telerin.semantica.recursos;

import static br.edu.iff.telerin.ast.Ast.em;
import static br.edu.iff.telerin.semantica.recursos.Cenario.COLUNA_NOME;
import static br.edu.iff.telerin.semantica.recursos.Cenario.COLUNA_NUMERO;
import static br.edu.iff.telerin.semantica.recursos.Cenario.COLUNA_PINO;
import static br.edu.iff.telerin.semantica.recursos.Cenario.COLUNA_VALOR;
import static br.edu.iff.telerin.semantica.recursos.Cenario.comRecursos;
import static br.edu.iff.telerin.semantica.recursos.Cenario.comRecursosESerial;
import static br.edu.iff.telerin.semantica.recursos.Cenario.inteiroEm;
import static br.edu.iff.telerin.semantica.recursos.Cenario.mensagens;
import static br.edu.iff.telerin.semantica.recursos.Cenario.nivelEm;
import static br.edu.iff.telerin.semantica.recursos.Cenario.recurso;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.ast.Ast;
import br.edu.iff.telerin.ast.Binaria;
import br.edu.iff.telerin.ast.Chamada;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.ast.Leitura;
import br.edu.iff.telerin.ast.Literal;
import br.edu.iff.telerin.ast.Pino;
import br.edu.iff.telerin.ast.Programa;
import br.edu.iff.telerin.ast.Recurso;
import br.edu.iff.telerin.ast.TipoSimples.Base;
import br.edu.iff.telerin.ast.Unaria;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

// Declarações de hauda: faixa, construtor de pino, valor inicial, PWM, serial e conflito de pino.
class RegrasDePinoTest {

    private static List<String> verificar(Programa programa) {
        return mensagens(new Cenario().verificar(programa));
    }

    private static String no(int linha, int coluna, String mensagem) {
        return em(linha, coluna) + ": " + mensagem;
    }

    // a + b na coluna do valor inicial
    private static Binaria somaEm(int linha, Expressao a, Expressao b) {
        return new Binaria(em(linha, COLUNA_VALOR), Binaria.Operador.SOMA, em(linha, COLUNA_VALOR + 2), a, b);
    }

    private static Recurso digital(int linha, Base base, String nome, String pino) {
        return recurso(linha, base, nome, Pino.Tipo.DIGITAL, pino);
    }

    private static Recurso analogico(int linha, String nome, String canal) {
        return recurso(linha, Base.ENTRADA_ANALOGICA, nome, Pino.Tipo.ANALOGICO, canal);
    }

    // ---- faixa do pino ----

    @Test
    void aceitaOsPinosDigitaisDe0Ate69() {
        assertTrue(verificar(comRecursos(
                digital(1, Base.ENTRADA_DIGITAL, "a", "0"),
                digital(2, Base.ENTRADA_DIGITAL, "b", "69"))).isEmpty());
    }

    @Test
    void rejeitaPinoDigital70NoNumeroDoPino() {
        assertEquals(List.of(no(4, COLUNA_NUMERO, "Pino digital inválido: 70 (leper aceita de 0 a 69)")),
                verificar(comRecursos(digital(4, Base.ENTRADA_DIGITAL, "a", "70"))));
    }

    @Test
    void aceitaOsCanaisAnalogicosDe0Ate15() {
        assertTrue(verificar(comRecursos(analogico(1, "a", "0"), analogico(2, "b", "15"))).isEmpty());
    }

    @Test
    void rejeitaCanalAnalogico16() {
        assertEquals(List.of(no(4, COLUNA_NUMERO, "Canal analógico inválido: 16 (leper_duinë aceita de 0 a 15)")),
                verificar(comRecursos(analogico(4, "a", "16"))));
    }

    @Test
    void numeroEmHexadecimalValePeloValor() {
        assertTrue(verificar(comRecursos(digital(1, Base.ENTRADA_DIGITAL, "a", "0x45"))).isEmpty());
        assertEquals(List.of(no(1, COLUNA_NUMERO, "Pino digital inválido: 70 (leper aceita de 0 a 69)")),
                verificar(comRecursos(digital(1, Base.ENTRADA_DIGITAL, "a", "0x46"))));
    }

    @Test
    void numeroGiganteNaoQuebraNemConflita() {
        // 99999999999 não cabe em int: a faixa é conferida em BigInteger. Dois iguais não conflitam.
        assertEquals(List.of(
                        no(1, COLUNA_NUMERO, "Pino digital inválido: 99999999999 (leper aceita de 0 a 69)"),
                        no(2, COLUNA_NUMERO, "Pino digital inválido: 99999999999 (leper aceita de 0 a 69)")),
                verificar(comRecursos(
                        digital(1, Base.ENTRADA_DIGITAL, "a", "99999999999"),
                        digital(2, Base.ENTRADA_DIGITAL, "b", "99999999999"))));
    }

    // ---- qual construtor serve a qual recurso ----

    @Test
    void leperDuineSoServeADuineMapa() {
        assertEquals(List.of(no(3, COLUNA_PINO, "leper_duinë só serve a duinë_mapa: led")),
                verificar(comRecursos(recurso(3, Base.SAIDA_DIGITAL, "led", Pino.Tipo.ANALOGICO, "0",
                        nivelEm(3, false)))));
    }

    @Test
    void duineMapaExigeLeperDuine() {
        assertEquals(List.of(no(3, COLUNA_PINO, "duinë_mapa exige leper_duinë: sensor")),
                verificar(comRecursos(digital(3, Base.ENTRADA_ANALOGICA, "sensor", "5"))));
    }

    @Test
    void construtorErradoNaoGeraPwmNemConflitoEmCascata() {
        // duinë_car em leper_duinë(0) é pino físico 54, sem PWM e igual a leper(54): só o erro do construtor.
        assertEquals(List.of(no(2, COLUNA_PINO, "leper_duinë só serve a duinë_mapa: m")),
                verificar(comRecursos(
                        digital(1, Base.ENTRADA_DIGITAL, "a", "54"),
                        recurso(2, Base.SAIDA_PWM, "m", Pino.Tipo.ANALOGICO, "0", inteiroEm(2, "0")))));
    }

    // ---- conflito de pino físico (e26) ----

    @Test
    void leper54ConflitaComLeperDuine0() {
        assertEquals(List.of(no(5, COLUNA_PINO, "Conflito de pino físico 54: b usa o mesmo pino de a")),
                verificar(comRecursos(digital(4, Base.ENTRADA_DIGITAL, "a", "54"), analogico(5, "b", "0"))));
    }

    @Test
    void conflitoVaiParaOSegundoMesmoComAnalogicoPrimeiro() {
        assertEquals(List.of(no(5, COLUNA_PINO, "Conflito de pino físico 69: b usa o mesmo pino de a")),
                verificar(comRecursos(analogico(4, "a", "15"), digital(5, Base.ENTRADA_DIGITAL, "b", "69"))));
    }

    @Test
    void doisRecursosNoMesmoPinoDigitalConflitam() {
        assertEquals(List.of(no(2, COLUNA_PINO, "Conflito de pino físico 13: b usa o mesmo pino de a")),
                verificar(comRecursos(
                        recurso(1, Base.SAIDA_DIGITAL, "a", Pino.Tipo.DIGITAL, "13", nivelEm(1, false)),
                        digital(2, Base.ENTRADA_DIGITAL, "b", "13"))));
    }

    @Test
    void pinosFisicosDiferentesNaoConflitam() {
        assertTrue(verificar(comRecursos(
                digital(1, Base.ENTRADA_DIGITAL, "a", "53"),
                analogico(2, "b", "0"),
                analogico(3, "c", "1"))).isEmpty());
    }

    @Test
    void doisRecursosNoMesmoCanalAnalogicoConflitam() {
        assertEquals(List.of(no(2, COLUNA_PINO, "Conflito de pino físico 57: b usa o mesmo pino de a")),
                verificar(comRecursos(analogico(1, "a", "3"), analogico(2, "b", "3"))));
    }

    @Test
    void pinoForaDaFaixaNaoConflita() {
        assertEquals(2, verificar(comRecursos(
                digital(1, Base.ENTRADA_DIGITAL, "a", "70"),
                digital(2, Base.ENTRADA_DIGITAL, "b", "70"))).size());
    }

    // ---- PWM (e25) ----

    @ParameterizedTest
    @ValueSource(strings = {"2", "7", "13", "44", "45", "46"})
    void duineCarAceitaOsPinosPwm(String pino) {
        assertTrue(verificar(comRecursos(
                recurso(1, Base.SAIDA_PWM, "m", Pino.Tipo.DIGITAL, pino, inteiroEm(1, "0")))).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"14", "22", "43", "47", "53", "54", "69"})
    void duineCarRejeitaPinoSemPwm(String pino) {
        assertEquals(List.of(no(1, COLUNA_NUMERO,
                        "Pino sem PWM: " + pino + " (duinë_car aceita 2 a 13 ou 44 a 46)")),
                verificar(comRecursos(
                        recurso(1, Base.SAIDA_PWM, "m", Pino.Tipo.DIGITAL, pino, inteiroEm(1, "0")))));
    }

    @Test
    void pwmSoImportaParaDuineCar() {
        assertTrue(verificar(comRecursos(
                recurso(1, Base.SAIDA_DIGITAL, "led", Pino.Tipo.DIGITAL, "22", nivelEm(1, true)))).isEmpty());
    }

    // ---- valor inicial: saída digital (e27) ----

    @Test
    void saidaDigitalSemValorInicialERejeitadaNoNomeDoRecurso() {
        assertEquals(List.of(no(2, COLUNA_NOME, "Valor inicial obrigatório: led (leper_car exige duimë ou dammë)")),
                verificar(comRecursos(digital(2, Base.SAIDA_DIGITAL, "led", "13"))));
    }

    @Test
    void saidaDigitalAceitaDuimeEDamme() {
        assertTrue(verificar(comRecursos(
                recurso(1, Base.SAIDA_DIGITAL, "a", Pino.Tipo.DIGITAL, "12", nivelEm(1, true)),
                recurso(2, Base.SAIDA_DIGITAL, "b", Pino.Tipo.DIGITAL, "13", nivelEm(2, false)))).isEmpty());
    }

    @Test
    void saidaDigitalRejeitaValorQueNaoENivelComAMensagemDaPassadaDeTipos() {
        assertEquals(List.of(no(2, COLUNA_VALOR, "Tipos incompatíveis: esperado duimë_dammë recebido canat")),
                verificar(comRecursos(
                        recurso(2, Base.SAIDA_DIGITAL, "led", Pino.Tipo.DIGITAL, "13", inteiroEm(2, "1")))));
    }

    @Test
    void valorInicialComNomeChamadaOuLeituraNaoEFechado() {
        String fechado = "Valor inicial de recurso deve ser fechado, sem nomes, chamadas nem leituras: led";
        List<Expressao> abertas = List.of(
                Ast.nome(em(2, COLUNA_VALOR), "limite"),
                new Chamada(em(2, COLUNA_VALOR), Ast.nome("f"), List.of()),
                new Leitura(em(2, COLUNA_VALOR), Leitura.Tipo.RELOGIO, Optional.empty()),
                somaEm(2, Ast.num(1), Ast.nome("limite")));
        for (Expressao aberta : abertas) {
            assertEquals(List.of(no(2, COLUNA_VALOR, fechado)),
                    verificar(comRecursos(
                            recurso(2, Base.SAIDA_DIGITAL, "led", Pino.Tipo.DIGITAL, "13", aberta))),
                    "expressão aberta: " + aberta);
        }
    }

    // ---- valor inicial: PWM ----

    @Test
    void pwmSemValorInicialERejeitado() {
        assertEquals(List.of(no(2, COLUNA_NOME, "Valor inicial obrigatório: m (duinë_car exige um canat_min de 0 a 255)")),
                verificar(comRecursos(digital(2, Base.SAIDA_PWM, "m", "3"))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "1", "255", "0xFF", "0b101"})
    void pwmAceitaValorDe0A255(String valor) {
        assertTrue(verificar(comRecursos(
                recurso(1, Base.SAIDA_PWM, "m", Pino.Tipo.DIGITAL, "3", inteiroEm(1, valor)))).isEmpty());
    }

    @Test
    void pwmRejeita256ComUmaSoMensagemDaPassadaDeTipos() {
        assertEquals(List.of(no(1, COLUNA_VALOR, "Valor fora da faixa de canat_min: 256")),
                verificar(comRecursos(
                        recurso(1, Base.SAIDA_PWM, "m", Pino.Tipo.DIGITAL, "3", inteiroEm(1, "256")))));
    }

    @Test
    void pwmRejeitaValorNegativoComUmaSoMensagem() {
        List<String> problemas = verificar(comRecursos(recurso(1, Base.SAIDA_PWM, "m", Pino.Tipo.DIGITAL, "3",
                new Unaria(em(1, COLUNA_VALOR), Unaria.Operador.MENOS, inteiroEm(1, "1")))));

        assertEquals(1, problemas.size(), problemas.toString());
        assertTrue(problemas.get(0).startsWith(em(1, COLUNA_VALOR) + ": "), problemas.get(0));
    }

    @Test
    void pwmRejeitaValorQueNaoEInteiroSemMensagemPropria() {
        // o tipo é da passada de tipos; esta passada não acrescenta nada por cima
        assertEquals(List.of(no(1, COLUNA_VALOR, "Tipos incompatíveis: esperado canat_min recebido duimë_dammë")),
                verificar(comRecursos(
                        recurso(1, Base.SAIDA_PWM, "m", Pino.Tipo.DIGITAL, "3", nivelEm(1, true)))));
    }

    @Test
    void pwmRejeitaRealComUmaSoMensagem() {
        List<String> problemas = verificar(comRecursos(recurso(1, Base.SAIDA_PWM, "m", Pino.Tipo.DIGITAL, "3",
                new Literal(em(1, COLUNA_VALOR), Literal.Categoria.REAL, "3.5"))));

        assertEquals(1, problemas.size(), problemas.toString());
        assertTrue(problemas.get(0).startsWith(em(1, COLUNA_VALOR) + ": Tipos incompatíveis"), problemas.get(0));
    }

    @Test
    void pwmAceitaExpressaoConstanteQueCabeEmCanatMin() {
        // 100 + 100 é calculada em canat_min (8 bits): 200 cabe
        assertTrue(verificar(comRecursos(recurso(1, Base.SAIDA_PWM, "m", Pino.Tipo.DIGITAL, "3",
                somaEm(1, Ast.num(100), Ast.num(100))))).isEmpty());
    }

    @Test
    void pwmRejeitaExpressaoConstanteQueEstouraCanatMinComUmaMensagem() {
        List<String> problemas = verificar(comRecursos(recurso(1, Base.SAIDA_PWM, "m", Pino.Tipo.DIGITAL, "3",
                somaEm(1, Ast.num(255), Ast.num(1)))));

        assertEquals(1, problemas.size(), problemas.toString());
        // o estouro da soma aponta o operador (coluna do valor + 2), não o início do valor
        assertTrue(problemas.get(0).startsWith(em(1, COLUNA_VALOR + 2) + ": Valor fora da faixa de canat_min: 256"),
                problemas.get(0));
    }

    @Test
    void valorInicialComNomeNaoEAvaliadoNemTipado() {
        // fechada() barra o nome antes da sessão: não há IllegalStateException de nome sem vínculo
        List<String> problemas = verificar(comRecursos(recurso(1, Base.SAIDA_PWM, "m", Pino.Tipo.DIGITAL, "3",
                Ast.nome(em(1, COLUNA_VALOR), "limite"))));

        assertEquals(List.of(no(1, COLUNA_VALOR,
                "Valor inicial de recurso deve ser fechado, sem nomes, chamadas nem leituras: m")), problemas);
    }

    // ---- entradas ----

    @Test
    void entradasProibemValorInicial() {
        assertEquals(List.of(
                        no(1, COLUNA_VALOR, "Entrada não admite valor inicial: a"),
                        no(2, COLUNA_VALOR, "Entrada não admite valor inicial: b"),
                        no(3, COLUNA_VALOR, "Entrada não admite valor inicial: c")),
                verificar(comRecursos(
                        recurso(1, Base.ENTRADA_DIGITAL, "a", Pino.Tipo.DIGITAL, "2", nivelEm(1, true)),
                        recurso(2, Base.ENTRADA_PULLUP, "b", Pino.Tipo.DIGITAL, "4", nivelEm(2, true)),
                        recurso(3, Base.ENTRADA_ANALOGICA, "c", Pino.Tipo.ANALOGICO, "0", inteiroEm(3, "0")))));
    }

    // ---- pinos da serial (e28) ----

    @ParameterizedTest
    @ValueSource(strings = {"0", "1"})
    void comSerialOsPinos0E1SaoReservados(String pino) {
        assertEquals(List.of(no(2, COLUNA_NUMERO,
                        "Pino reservado pela serial: " + pino + " (os pinos 0 e 1 são da UART0)")),
                verificar(comRecursosESerial(
                        recurso(2, Base.SAIDA_DIGITAL, "tx", Pino.Tipo.DIGITAL, pino, nivelEm(2, false)))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "1"})
    void pwmNosPinos0E1ComSerialTemAsDuasMensagensNoMesmoPino(String pino) {
        // os pinos 0 e 1 não têm PWM e são da UART0: dois erros distintos, os dois no número do pino
        assertEquals(List.of(
                        no(2, COLUNA_NUMERO, "Pino reservado pela serial: " + pino + " (os pinos 0 e 1 são da UART0)"),
                        no(2, COLUNA_NUMERO, "Pino sem PWM: " + pino + " (duinë_car aceita 2 a 13 ou 44 a 46)")),
                verificar(comRecursosESerial(
                        recurso(2, Base.SAIDA_PWM, "m", Pino.Tipo.DIGITAL, pino, inteiroEm(2, "0")))));
    }

    @Test
    void semSerialOsPinos0E1ServemNormalmente() {
        assertTrue(verificar(comRecursos(
                recurso(1, Base.SAIDA_DIGITAL, "tx", Pino.Tipo.DIGITAL, "1", nivelEm(1, false)),
                digital(2, Base.ENTRADA_DIGITAL, "rx", "0"))).isEmpty());
    }

    @Test
    void comSerialOsOutrosPinosEOsCanaisAnalogicosFicamLivres() {
        assertTrue(verificar(comRecursosESerial(
                digital(1, Base.ENTRADA_DIGITAL, "a", "2"),
                analogico(2, "b", "0"))).isEmpty());
    }

    @Test
    void pinoQueQuebraDuasRegrasRecebeAsDuasMensagens() {
        // duinë_car em leper(1) com serial: reservado e sem PWM (mesma posição, ordem pela mensagem).
        assertEquals(List.of(
                        no(2, COLUNA_NUMERO, "Pino reservado pela serial: 1 (os pinos 0 e 1 são da UART0)"),
                        no(2, COLUNA_NUMERO, "Pino sem PWM: 1 (duinë_car aceita 2 a 13 ou 44 a 46)")),
                verificar(comRecursosESerial(
                        recurso(2, Base.SAIDA_PWM, "m", Pino.Tipo.DIGITAL, "1", inteiroEm(2, "0")))));
    }
}
