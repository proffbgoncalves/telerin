package br.edu.iff.telerin.ri;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import br.edu.iff.telerin.ast.Binaria;
import br.edu.iff.telerin.ast.Pino;
import br.edu.iff.telerin.ast.Posicao;
import br.edu.iff.telerin.semantica.constantes.ValorConstante;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.Capacidade;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipo.TipoRecurso;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import br.edu.iff.telerin.semantica.tipo.Vetor;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

// Um programa montado à mão, sem passar pela tradução: a representação se sustenta sozinha.
class ImpressoraRiTest {

    private static final TipoInteiro CANAT = TipoInteiro.CANAT;

    private static Imediato inteiro(long valor) {
        return new Imediato(new ValorConstante.Inteiro(BigInteger.valueOf(valor), CANAT), CANAT);
    }

    private static Variavel temporario(int numero, TipoSemantico tipo) {
        return new Variavel(String.valueOf(numero), tipo, Variavel.Especie.TEMPORARIO);
    }

    private static List<String> linhas(ProgramaRi programa) {
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        new ImpressoraRi(new PrintStream(saida, true, StandardCharsets.UTF_8)).imprimir(programa);
        return saida.toString(StandardCharsets.UTF_8).lines().toList();
    }

    @Test
    void imprimeUmProgramaMontadoAMao() {
        Variavel led = new Variavel("led", new TipoRecurso(Capacidade.SAIDA_DIGITAL), Variavel.Especie.RECURSO);
        Variavel valores = new Variavel("valores", new Vetor(CANAT, 3), Variavel.Especie.GLOBAL);
        Variavel i = new Variavel("i", CANAT, Variavel.Especie.LOCAL);
        Variavel a = new Variavel("a", CANAT, Variavel.Especie.PARAMETRO);
        Variavel teste = temporario(1, Basico.LOGICO);
        Variavel indice = temporario(2, CANAT);
        Variavel elemento = temporario(3, CANAT);
        Variavel proximo = temporario(4, CANAT);
        Variavel dobro = temporario(1, CANAT);

        ProgramaRi programa = new ProgramaRi(
                List.of(new ProgramaRi.Recurso(led, Pino.Tipo.DIGITAL, 13,
                        Optional.of(new Imediato(new ValorConstante.Nivel(false), Basico.NIVEL)))),
                List.of(new ProgramaRi.Global(valores, Optional.of(new Imediato(new ValorConstante.Vetor(List.of(
                        inteiro(1).valor(), inteiro(2).valor(), inteiro(3).valor())), valores.tipo())))),
                List.of(new ProgramaRi.Funcao("dobro", CANAT, List.of(a), List.of(
                        new Instrucao.Calcula(dobro, new Operacao.Aritmetica(Binaria.Operador.SOMA, a, a,
                                Optional.of(Falha.em(new Posicao(4, 7), CodigoErro.I_RANGE)))),
                        new Instrucao.Retorna(Optional.of(dobro))))),
                List.of(new Instrucao.IniciaSerial(9600)),
                List.of(new Instrucao.Escopo(List.of(
                        new Instrucao.Declara(i, inteiro(0)),
                        new Instrucao.Laco(1,
                                List.of(new Instrucao.Calcula(teste, new Operacao.Comparacao(
                                                Binaria.Operador.MENOR, i, inteiro(9))),
                                        new Instrucao.SaiSeNao(teste, 1)),
                                List.of(new Instrucao.Calcula(indice, new Operacao.Indice(i, 3,
                                                Falha.em(new Posicao(8, 9), CodigoErro.V_INDEX))),
                                        new Instrucao.Calcula(elemento, new Operacao.Elemento(valores, indice)),
                                        new Instrucao.Imprime(elemento, true)),
                                List.of(new Instrucao.Calcula(proximo, new Operacao.Aritmetica(
                                                Binaria.Operador.SOMA, i, inteiro(1),
                                                Optional.of(Falha.em(new Posicao(7, 30), CodigoErro.I_RANGE)))),
                                        new Instrucao.Atribui(i, proximo)))))));

        assertEquals(List.of(
                "recurso led: leper_car = leper(13) : dammë",
                "global valores: [canat; 3] = [1, 2, 3]",
                "função dobro(a: canat): canat",
                "  %1: canat = a + a ou I-RANGE @4:7",
                "  retorna %1",
                "minya",
                "  serial inicia 9600",
                "vola",
                "  escopo",
                "    i: canat = 0",
                "    laço L1",
                "      %1: né_lambë = i < 9",
                "      sai de L1 se não %1",
                "    corpo L1",
                "      %2: canat = índice i de 3 ou V-INDEX @8:9",
                "      %3: canat = valores[%2]",
                "      imprime linha %3: canat",
                "    continua L1",
                "      %4: canat = i + 1 ou I-RANGE @7:30",
                "      i := %4",
                "    fim L1"), linhas(programa));
    }

    @Test
    void variaveisDeMesmoNomeSaoDiferentes() {
        assertNotEquals(new Variavel("x", CANAT, Variavel.Especie.LOCAL), new Variavel("x", CANAT, Variavel.Especie.LOCAL));
    }

    @Test
    void operacaoRecusaTiposDiferentesEOperadorDeOutraFamilia() {
        Imediato real = new Imediato(new ValorConstante.Real(1f), Basico.REAL);
        assertThrows(IllegalArgumentException.class, () ->
                new Operacao.Aritmetica(Binaria.Operador.SOMA, inteiro(1), real, Optional.empty()));
        assertThrows(IllegalArgumentException.class, () ->
                new Operacao.Aritmetica(Binaria.Operador.MENOR, inteiro(1), inteiro(1), Optional.empty()));
        assertThrows(IllegalArgumentException.class, () ->
                new Operacao.Comparacao(Binaria.Operador.E, inteiro(1), inteiro(1)));
    }
}
