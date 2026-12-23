package br.edu.iff.telerin.ri;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import br.edu.iff.telerin.ast.Binaria;
import br.edu.iff.telerin.ast.OperacaoBits;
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

    // Dois laços aninhados com saltos para os dois: cada salto leva o número do laço de destino, que não
    // é necessariamente o mais próximo na impressão. Cobre também as formas de hardware e de decisão.
    @Test
    void imprimeSaltosParaLacosAninhadosEAsAcoesDeHardware() {
        TipoInteiro voltas = new TipoInteiro(false, 32);
        TipoInteiro byteSemSinal = TipoInteiro.CANAT_MIN;
        TipoInteiro adc = new TipoInteiro(false, 16);
        Variavel led = new Variavel("led", new TipoRecurso(Capacidade.SAIDA_DIGITAL), Variavel.Especie.RECURSO);
        Variavel brilho = new Variavel("brilho", new TipoRecurso(Capacidade.SAIDA_PWM), Variavel.Especie.RECURSO);
        Variavel botao = new Variavel("botao", new TipoRecurso(Capacidade.ENTRADA_DIGITAL), Variavel.Especie.RECURSO);
        Variavel sensor = new Variavel("sensor", new TipoRecurso(Capacidade.ENTRADA_ANALOGICA),
                Variavel.Especie.RECURSO);
        Variavel limite = new Variavel("LIMITE", CANAT, Variavel.Especie.CONSTANTE);
        Variavel inicio = new Variavel("inicio", Basico.INSTANTE, Variavel.Especie.GLOBAL);
        Variavel tabela = new Variavel("tabela", new Vetor(byteSemSinal, 2), Variavel.Especie.GLOBAL);
        Variavel saida = new Variavel("saida", led.tipo(), Variavel.Especie.PARAMETRO);
        Variavel recebido = new Variavel("b", byteSemSinal, Variavel.Especie.CONSTANTE);
        Imediato um = new Imediato(new ValorConstante.Inteiro(BigInteger.ONE, byteSemSinal), byteSemSinal);
        Imediato zeroVoltas = new Imediato(new ValorConstante.Inteiro(BigInteger.ZERO, voltas), voltas);
        Imediato umaVolta = new Imediato(new ValorConstante.Inteiro(BigInteger.ONE, voltas), voltas);

        Variavel agora = temporario(1, Basico.INSTANTE);
        Variavel nivel = temporario(1, Basico.NIVEL);
        Variavel apertado = temporario(2, Basico.LOGICO);
        Variavel leitura = temporario(3, adc);
        Variavel reduzida = temporario(4, byteSemSinal);
        Variavel opcional = temporario(5, Basico.OPCIONAL);
        Variavel presente = temporario(6, Basico.LOGICO);
        Variavel deslocado = temporario(7, byteSemSinal);
        Variavel copia = temporario(8, tabela.tipo());
        Variavel lista = temporario(9, tabela.tipo());
        Variavel restam = temporario(10, voltas);
        Variavel ha = temporario(11, Basico.LOGICO);
        Variavel negado = temporario(12, Basico.LOGICO);
        Variavel oposto = temporario(13, CANAT);
        Variavel menos = temporario(14, voltas);

        ProgramaRi programa = new ProgramaRi(
                List.of(new ProgramaRi.Recurso(led, Pino.Tipo.DIGITAL, 13,
                                Optional.of(new Imediato(new ValorConstante.Nivel(true), Basico.NIVEL))),
                        new ProgramaRi.Recurso(brilho, Pino.Tipo.DIGITAL, 9, Optional.of(um)),
                        new ProgramaRi.Recurso(botao, Pino.Tipo.DIGITAL, 2, Optional.empty()),
                        new ProgramaRi.Recurso(sensor, Pino.Tipo.ANALOGICO, 0, Optional.empty())),
                List.of(new ProgramaRi.Global(limite, Optional.of(inteiro(10))),
                        new ProgramaRi.Global(inicio, Optional.empty()),
                        new ProgramaRi.Global(tabela, Optional.of(new Imediato(new ValorConstante.Vetor(
                                List.of(um.valor(), um.valor())), tabela.tipo())))),
                List.of(new ProgramaRi.Funcao("pisca", Basico.VAZIO, List.of(saida), List.of(
                        new Instrucao.EscreveDigital(saida, new Imediato(new ValorConstante.Nivel(false),
                                Basico.NIVEL)),
                        new Instrucao.Espera(new Imediato(new ValorConstante.Duracao(500), Basico.DURACAO)),
                        new Instrucao.Retorna(Optional.empty())))),
                List.of(new Instrucao.IniciaSerial(9600),
                        new Instrucao.Calcula(agora, new Operacao.Relogio()),
                        new Instrucao.Atribui(inicio, agora)),
                List.of(new Instrucao.Calcula(nivel, new Operacao.LeituraDigital(botao)),
                        new Instrucao.Calcula(apertado, new Operacao.Comparacao(Binaria.Operador.IGUAL, nivel,
                                new Imediato(new ValorConstante.Nivel(true), Basico.NIVEL))),
                        new Instrucao.Decisao(apertado,
                                List.of(new Instrucao.Executa(new Operacao.Chamada("pisca", List.of(led)))),
                                List.of(new Instrucao.Calcula(leitura, new Operacao.LeituraAnalogica(sensor)),
                                        new Instrucao.Calcula(reduzida, new Operacao.Conversao(byteSemSinal, leitura,
                                                Optional.of(Falha.em(new Posicao(12, 5), CodigoErro.I_RANGE)))),
                                        new Instrucao.EscrevePwm(brilho, reduzida))),
                        new Instrucao.Calcula(opcional, new Operacao.LeituraSerial()),
                        new Instrucao.Calcula(presente, new Operacao.Presenca(opcional)),
                        new Instrucao.Decisao(presente, List.of(
                                new Instrucao.Calcula(recebido, new Operacao.Conteudo(opcional)),
                                new Instrucao.Calcula(deslocado, new Operacao.Bits(OperacaoBits.Operador.DESLOCA_ESQUERDA,
                                        byteSemSinal, recebido, Optional.of(um), Optional.of(Falha.em(
                                                new Posicao(15, 9), CodigoErro.B_SHIFT, CodigoErro.I_RANGE)))),
                                new Instrucao.EscreveByte(deslocado),
                                new Instrucao.Calcula(copia, new Operacao.Copia(tabela)),
                                new Instrucao.Calcula(lista, new Operacao.Lista((Vetor) tabela.tipo(),
                                        List.of(deslocado, recebido))),
                                new Instrucao.AtribuiElemento(tabela, um, deslocado)), List.of()),
                        new Instrucao.Calcula(restam, new Operacao.Contagem(limite,
                                Falha.em(new Posicao(20, 15), CodigoErro.R_COUNT))),
                        new Instrucao.Laco(1,
                                List.of(new Instrucao.Calcula(ha, new Operacao.Comparacao(
                                                Binaria.Operador.DIFERENTE, restam, zeroVoltas)),
                                        new Instrucao.SaiSeNao(ha, 1)),
                                List.of(new Instrucao.Laco(2, List.of(),
                                                List.of(new Instrucao.Calcula(negado, new Operacao.NaoLogico(presente)),
                                                        new Instrucao.Decisao(negado,
                                                                List.of(new Instrucao.Continua(2)),
                                                                List.of(new Instrucao.Interrompe(1))),
                                                        new Instrucao.Interrompe(2)),
                                                List.of(new Instrucao.SaiSeNao(presente, 2))),
                                        new Instrucao.Calcula(oposto, new Operacao.Negativo(limite,
                                                Optional.of(Falha.em(new Posicao(23, 21), CodigoErro.I_RANGE)))),
                                        new Instrucao.Imprime(new Imediato(new ValorConstante.Texto("\"fim\""),
                                                Basico.TEXTO), false),
                                        new Instrucao.Imprime(new Imediato(new ValorConstante.Real(2.5f),
                                                Basico.REAL), true),
                                        new Instrucao.Continua(1)),
                                List.of(new Instrucao.Calcula(menos, new Operacao.Aritmetica(
                                                Binaria.Operador.SUBTRACAO, restam, umaVolta, Optional.empty())),
                                        new Instrucao.Atribui(restam, menos)))));

        assertEquals(List.of(
                "recurso led: leper_car = leper(13) : duimë",
                "recurso brilho: duinë_car = leper(9) : 1",
                "recurso botao: leper_mapa = leper(2)",
                "recurso sensor: duinë_mapa = leper_duinë(0)",
                "constante LIMITE: canat = 10",
                "global inicio: lúmë<lúmë_min>",
                "global tabela: [canat_min; 2] = [1, 1]",
                "função pisca(saida: leper_car): aba_car",
                "  digital saida := dammë",
                "  espera 500ms",
                "  retorna",
                "minya",
                "  serial inicia 9600",
                "  %1: lúmë<lúmë_min> = lê relógio",
                "  inicio := %1",
                "vola",
                "  %1: duimë_dammë = lê digital botao",
                "  %2: né_lambë = %1 == duimë",
                "  se %2",
                "    chama pisca(led)",
                "  senão",
                "    %3: canat_min<16> = lê analógica sensor",
                "    %4: canat_min = converte %3: canat_min<16> ou I-RANGE @12:5",
                "    pwm brilho := %4",
                "  %5: mapa_min = lê serial",
                "  %6: né_lambë = presença de %5",
                "  se %6",
                "    b: canat_min = conteúdo de %5",
                "    %7: canat_min = þarma_min b, 1 ou B-SHIFT/I-RANGE @15:9",
                "    escreve byte %7",
                "    %8: [canat_min; 2] = copia tabela",
                "    %9: [canat_min; 2] = [%7, b]",
                "    tabela[1] := %7",
                "  %10: canat_min<32> = contagem LIMITE ou R-COUNT @20:15",
                "  laço L1",
                "    %11: né_lambë = %10 != 0",
                "    sai de L1 se não %11",
                "  corpo L1",
                "    laço L2",
                "    corpo L2",
                "      %12: né_lambë = abá %6",
                "      se %12",
                "        continua em L2",
                "      senão",
                "        sai de L1",
                "      sai de L2",
                "    continua L2",
                "      sai de L2 se não %6",
                "    fim L2",
                "    %13: canat = - LIMITE ou I-RANGE @23:21",
                "    imprime \"fim\": lambë",
                "    imprime linha 2.5: duinë",
                "    continua em L1",
                "  continua L1",
                "    %14: canat_min<32> = %10 - 1",
                "    %10 := %14",
                "  fim L1"), linhas(programa));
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
