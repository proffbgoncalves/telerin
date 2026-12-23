package br.edu.iff.telerin.semantica.recursos;

import static br.edu.iff.telerin.ast.Ast.em;
import static br.edu.iff.telerin.ast.Ast.id;
import static br.edu.iff.telerin.ast.Ast.tipo;
import static br.edu.iff.telerin.semantica.recursos.Cenario.mensagens;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.ast.Ast;
import br.edu.iff.telerin.ast.Atribuicao;
import br.edu.iff.telerin.ast.Binaria;
import br.edu.iff.telerin.ast.Bloco;
import br.edu.iff.telerin.ast.Chamada;
import br.edu.iff.telerin.ast.ComandoChamada;
import br.edu.iff.telerin.ast.Condicional;
import br.edu.iff.telerin.ast.Conversao;
import br.edu.iff.telerin.ast.Duracao;
import br.edu.iff.telerin.ast.EscritaRecurso;
import br.edu.iff.telerin.ast.Espera;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.ast.Funcao;
import br.edu.iff.telerin.ast.Impressao;
import br.edu.iff.telerin.ast.InicioSerial;
import br.edu.iff.telerin.ast.Inteiro;
import br.edu.iff.telerin.ast.ItemBloco;
import br.edu.iff.telerin.ast.Leitura;
import br.edu.iff.telerin.ast.Literal;
import br.edu.iff.telerin.ast.Pino;
import br.edu.iff.telerin.ast.Programa;
import br.edu.iff.telerin.ast.Recurso;
import br.edu.iff.telerin.ast.TipoSimples.Base;
import br.edu.iff.telerin.ast.Variavel;
import br.edu.iff.telerin.semantica.nomes.ResultadoNomes;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipos.VerificadorTipos;
import br.edu.iff.telerin.semantica.tipos.VerificadorTipos.Sessao;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

// Os casos de aceitação da issue #19, montados à mão com as posições dos arquivos de
// testes/sintatico: e14, e20, e25, e26, e27, e28 e e33 rejeitados; as seções 10.2, 19.1 e 19.2 aceitas.
class VerificadorRecursosTest {

    // minya_lambë 9600;   o comando na coluna 5 e a taxa na 17, como nos arquivos .tel
    private static InicioSerial serial(int linha) {
        return new InicioSerial(em(linha, 5), new Inteiro(em(linha, 17), "9600"));
    }

    private static Bloco bloco(int linha, int coluna, ItemBloco... itens) {
        return new Bloco(em(linha, coluna), List.of(itens));
    }

    // leper_car led = leper(13) : dammë;   (linha 4 nos arquivos e13, e14, e28...)
    private static Recurso recurso(int linha, Base base, int colunaNome, String nome, Pino.Tipo tipoDoPino,
                                   int colunaPino, String numero, Optional<Expressao> valor) {
        Pino pino = new Pino(em(linha, colunaPino), tipoDoPino,
                new Inteiro(em(linha, colunaPino + tipoDoPino.palavra().length() + 1), numero));
        return new Recurso(em(linha, 5), tipo(em(linha, 5), base), id(em(linha, colunaNome), nome), pino,
                valor);
    }

    private static Literal literal(int linha, int coluna, Literal.Categoria categoria, String lexema) {
        return new Literal(em(linha, coluna), categoria, lexema);
    }

    // ---- casos rejeitados ----

    @Test
    void e13LogicoEmSaidaDigital() {
        // ela car_duimë né han led;   o recurso é leper_car, certo: o erro é o valor, não um nível.
        Cenario cenario = new Cenario();
        Recurso led = recurso(4, Base.SAIDA_DIGITAL, 15, "led", Pino.Tipo.DIGITAL, 21, "13",
                Optional.of(literal(4, 31, Literal.Categoria.BAIXO, "dammë")));
        ItemBloco escrita = new EscritaRecurso(em(10, 5), EscritaRecurso.Modo.DIGITAL,
                literal(10, 19, Literal.Categoria.VERDADEIRO, "né"), cenario.uso(em(10, 29), "led"));

        Programa programa = Ast.programa(List.of(led), List.of(), List.of(),
                bloco(6, 7, serial(7)), bloco(9, 6, escrita));

        assertEquals(List.of("10:19: Tipos incompatíveis: esperado duimë_dammë recebido né_lambë"),
                mensagens(cenario.verificar(programa)));
    }

    @Test
    void e23DuracaoNaoInteira() {
        // ela lúmë_dammë lúmë(1, 3);   1/3 s não são milissegundos inteiros
        Duracao terco = new Duracao(em(8, 20), new Inteiro(em(8, 25), "1"), new Inteiro(em(8, 28), "3"));
        ItemBloco espera = new Espera(em(8, 5), terco);

        Programa programa = Ast.programa(List.of(), List.of(), List.of(),
                bloco(4, 7, serial(5)), bloco(7, 6, espera));

        assertEquals(List.of("8:20: Duração inválida: lúmë(1, 3)"),
                mensagens(new Cenario().verificar(programa)));
    }

    @Test
    void e14EscritaEmEntrada() {
        Cenario cenario = new Cenario();
        Recurso botao = recurso(4, Base.ENTRADA_DIGITAL, 16, "botao", Pino.Tipo.DIGITAL, 24, "2", Optional.empty());
        ItemBloco escrita = new EscritaRecurso(em(10, 5), EscritaRecurso.Modo.DIGITAL,
                Ast.nivel(true), cenario.uso(em(10, 29), "botao"));

        Programa programa = Ast.programa(List.of(botao), List.of(), List.of(),
                bloco(6, 7, serial(7)), bloco(9, 6, escrita));

        assertEquals(List.of("10:29: Recurso inadequado para car_duimë: botao é leper_mapa, exige leper_car"),
                mensagens(cenario.verificar(programa)));
    }

    @Test
    void e20DeclaracaoAntesDeMinyaLambe() {
        Variavel x = new Variavel(em(5, 5), tipo(em(5, 5), Base.INTEIRO), id(em(5, 11), "x"), Optional.of(Ast.num(1)));

        Programa programa = Ast.programa(List.of(), List.of(), List.of(), bloco(4, 7, x, serial(6)), Ast.bloco());

        assertEquals(List.of("6:5: minya_lambë deve ser o primeiro item de minya"),
                mensagens(new Cenario().verificar(programa)));
    }

    @Test
    void e25PwmNoPino22() {
        Recurso motor = recurso(4, Base.SAIDA_PWM, 15, "motor", Pino.Tipo.DIGITAL, 23, "22",
                Optional.of(literal(4, 35, Literal.Categoria.INTEIRO, "0")));

        Programa programa = Ast.programa(List.of(motor), List.of(), List.of(), bloco(6, 7, serial(7)), Ast.bloco());

        assertEquals(List.of("4:29: Pino sem PWM: 22 (duinë_car aceita 2 a 13 ou 44 a 46)"),
                mensagens(new Cenario().verificar(programa)));
    }

    @Test
    void e26ConflitoDePino() {
        Recurso a = recurso(4, Base.ENTRADA_DIGITAL, 16, "a", Pino.Tipo.DIGITAL, 20, "54", Optional.empty());
        Recurso b = recurso(5, Base.ENTRADA_ANALOGICA, 16, "b", Pino.Tipo.ANALOGICO, 20, "0", Optional.empty());

        Programa programa = Ast.programa(List.of(a, b), List.of(), List.of(), bloco(7, 7, serial(8)), Ast.bloco());

        assertEquals(List.of("5:20: Conflito de pino físico 54: b usa o mesmo pino de a"),
                mensagens(new Cenario().verificar(programa)));
    }

    @Test
    void e27SaidaSemValorInicial() {
        Recurso led = recurso(4, Base.SAIDA_DIGITAL, 15, "led", Pino.Tipo.DIGITAL, 21, "13", Optional.empty());

        Programa programa = Ast.programa(List.of(led), List.of(), List.of(), bloco(6, 7, serial(7)), Ast.bloco());

        assertEquals(List.of("4:15: Valor inicial obrigatório: led (leper_car exige duimë ou dammë)"),
                mensagens(new Cenario().verificar(programa)));
    }

    @Test
    void e28PinoDaSerial() {
        Recurso tx = recurso(4, Base.SAIDA_DIGITAL, 15, "tx", Pino.Tipo.DIGITAL, 20, "1",
                Optional.of(literal(4, 31, Literal.Categoria.BAIXO, "dammë")));

        Programa programa = Ast.programa(List.of(tx), List.of(), List.of(), bloco(6, 7, serial(7)), Ast.bloco());

        assertEquals(List.of("4:26: Pino reservado pela serial: 1 (os pinos 0 e 1 são da UART0)"),
                mensagens(new Cenario().verificar(programa)));
    }

    @Test
    void e33InstanteLidoAntesDeIniciar() {
        Cenario cenario = new Cenario();
        Variavel inicio = new Variavel(em(4, 1), tipo(em(4, 1), Base.INSTANTE), id(em(4, 16), "inicio"),
                Optional.empty());
        Binaria diferenca = new Binaria(em(6, 14), Binaria.Operador.SUBTRACAO, em(6, 23),
                new Leitura(em(6, 14), Leitura.Tipo.RELOGIO, Optional.empty()), cenario.uso(em(6, 25), "inicio"));
        ItemBloco d = new Variavel(em(6, 5), tipo(em(6, 5), Base.DURACAO), id(em(6, 10), "d"), Optional.of(diferenca));
        ItemBloco atribui = new Atribuicao(em(7, 5), cenario.uso(em(7, 5), "inicio"),
                new Leitura(em(7, 14), Leitura.Tipo.RELOGIO, Optional.empty()));

        Programa programa = Ast.programa(List.of(), List.of(inicio), List.of(), bloco(5, 7, d, atribui), Ast.bloco());

        assertEquals(List.of("6:25: Instante global lido antes de ser inicializado: inicio"),
                mensagens(cenario.verificar(programa)));
    }

    // ---- exemplos do enunciado, aceitos ----

    @Test
    void secao19_1LedAceita() {
        Cenario cenario = new Cenario();
        Recurso led = recurso(2, Base.SAIDA_DIGITAL, 15, "led", Pino.Tipo.DIGITAL, 21, "13",
                Optional.of(literal(2, 31, Literal.Categoria.BAIXO, "dammë")));
        ItemBloco escrita = new EscritaRecurso(em(5, 14), EscritaRecurso.Modo.DIGITAL, Ast.nivel(true),
                cenario.uso(em(5, 40), "led"));

        Programa programa = Ast.programa(List.of(led), List.of(), List.of(), bloco(4, 7), bloco(5, 6, escrita));

        assertTrue(cenario.verificar(programa).semErros());
    }

    @Test
    void secao19_2LeituraEPwmAceita() {
        Cenario cenario = new Cenario();
        List<Recurso> recursos = List.of(
                recurso(2, Base.ENTRADA_PULLUP, 18, "botao", Pino.Tipo.DIGITAL, 26, "2", Optional.empty()),
                recurso(3, Base.ENTRADA_ANALOGICA, 18, "sensor", Pino.Tipo.ANALOGICO, 29, "0", Optional.empty()),
                recurso(4, Base.SAIDA_PWM, 15, "motor", Pino.Tipo.DIGITAL, 23, "3",
                        Optional.of(literal(4, 35, Literal.Categoria.INTEIRO, "0"))));
        Funcao ajustar = Ast.funcao(tipo(Base.VAZIO), "ajustar",
                List.of(Ast.param(tipo(Base.SAIDA_PWM), "saida"), Ast.param(tipo(Base.BYTE), "intensidade")),
                Ast.bloco(new EscritaRecurso(Ast.P, EscritaRecurso.Modo.PWM,
                        cenario.usoDeParametro(em(8, 20), "ajustar", "intensidade"),
                        cenario.usoDeParametro(em(8, 40), "ajustar", "saida"))));
        List<ItemBloco> vola = List.of(
                Ast.var(tipo(Base.BYTE, "16"), "leitura",
                        new Leitura(Ast.P, Leitura.Tipo.ANALOGICA, Optional.of(cenario.uso("sensor")))),
                Ast.var(tipo(Base.BYTE), "potencia", new Conversao(Ast.P, tipo(Base.BYTE),
                        Ast.bin(Binaria.Operador.DIVISAO, Ast.nome("leitura"), Ast.num(4)))),
                new Condicional(Ast.P, Ast.bin(Binaria.Operador.IGUAL,
                        new Leitura(Ast.P, Leitura.Tipo.DIGITAL, Optional.of(cenario.uso("botao"))), Ast.nivel(false)),
                        Optional.empty(), Ast.bloco(chamaAjustar(cenario, Ast.nome("potencia"))),
                        Optional.of(Ast.bloco(chamaAjustar(cenario, Ast.num(0))))),
                new Condicional(Ast.P, new Leitura(Ast.P, Leitura.Tipo.SERIAL, Optional.empty()),
                        Optional.of(id("recebido")),
                        Ast.bloco(new Impressao(Ast.P, Impressao.Modo.ESCREVE_BYTE,
                                cenario.usoLocal(em(14, 20), "recebido", TipoInteiro.CANAT_MIN))),
                        Optional.empty()),
                new Espera(Ast.P, new Duracao(Ast.P, new Inteiro(Ast.P, "1"), new Inteiro(Ast.P, "100"))));

        Programa programa = Ast.programa(recursos, List.of(), List.of(ajustar), bloco(10, 7, serial(11)),
                new Bloco(Ast.P, vola));

        assertEquals(List.of(), mensagens(cenario.verificar(programa)));
    }

    // ela ajustar(motor, <intensidade>);
    private static ItemBloco chamaAjustar(Cenario cenario, Expressao intensidade) {
        return new ComandoChamada(Ast.P, new Chamada(Ast.P, cenario.uso("ajustar"),
                List.of(cenario.uso("motor"), intensidade)));
    }

    @Test
    void secao10_2SaidaSerialAceita() {
        Programa programa = Ast.programa(List.of(), List.of(), List.of(), bloco(2, 7, serial(3)),
                Ast.bloco(
                        Ast.imprime(Ast.texto("\"Ola\"")),
                        new Impressao(Ast.P, Impressao.Modo.IMPRIME, Ast.num(1)),
                        new Impressao(Ast.P, Impressao.Modo.ESCREVE_BYTE, Ast.num(65))));

        assertTrue(new Cenario().verificar(programa).semErros());
    }

    @Test
    void secao8InstanteGlobalAdiadoAceito() {
        Cenario cenario = new Cenario();
        Variavel instante = new Variavel(em(2, 1), tipo(em(2, 1), Base.INSTANTE), id(em(2, 16), "instanteInicial"),
                Optional.empty());
        ItemBloco atribui = new Atribuicao(em(4, 5), cenario.uso(em(4, 5), "instanteInicial"),
                new Leitura(em(4, 25), Leitura.Tipo.RELOGIO, Optional.empty()));

        Programa programa = Ast.programa(List.of(), List.of(instante), List.of(), bloco(3, 7, atribui), Ast.bloco());

        assertTrue(cenario.verificar(programa).semErros());
    }

    // ---- serial só numa função que ninguém chama ----

    @Test
    void serialSoEmFuncaoNuncaChamadaAindaExigeMinyaLambeEmMinya() {
        Funcao mostra = Ast.funcao(tipo(Base.VAZIO), "mostra", List.of(), Ast.bloco(Ast.imprime(Ast.num(1))));
        Programa semMinyaLambe = Ast.programa(List.of(), List.of(), List.of(mostra), bloco(4, 7), Ast.bloco());
        Programa comMinyaLambe = Ast.programa(List.of(), List.of(), List.of(mostra), bloco(4, 7, serial(5)),
                Ast.bloco());

        assertEquals(List.of("4:7: Operação serial exige minya_lambë como primeiro item de minya"),
                mensagens(new Cenario().verificar(semMinyaLambe)));
        assertTrue(new Cenario().verificar(comMinyaLambe).semErros());
    }

    // ---- API ----

    @Test
    void problemasDeRegrasDiferentesSaemEmOrdemDePosicao() {
        Recurso tx = recurso(9, Base.SAIDA_DIGITAL, 15, "tx", Pino.Tipo.DIGITAL, 20, "1", Optional.empty());
        Recurso motor = recurso(3, Base.SAIDA_PWM, 15, "motor", Pino.Tipo.DIGITAL, 23, "22",
                Optional.of(literal(3, 35, Literal.Categoria.INTEIRO, "300")));
        Variavel x = new Variavel(em(6, 5), tipo(em(6, 5), Base.INTEIRO), id(em(6, 11), "x"), Optional.of(Ast.num(1)));

        Programa programa = Ast.programa(List.of(tx, motor), List.of(), List.of(),
                bloco(5, 7, x, serial(7)), Ast.bloco());

        assertEquals(List.of(
                        "3:29: Pino sem PWM: 22 (duinë_car aceita 2 a 13 ou 44 a 46)",
                        "3:35: Valor fora da faixa de canat_min: 300",
                        "7:5: minya_lambë deve ser o primeiro item de minya",
                        "9:15: Valor inicial obrigatório: tx (leper_car exige duimë ou dammë)",
                        "9:26: Pino reservado pela serial: 1 (os pinos 0 e 1 são da UART0)"),
                mensagens(new Cenario().verificar(programa)));
    }

    @Test
    void oMesmoVerificadorPodeSerReaproveitadoComSessoesDiferentes() {
        VerificadorRecursos verificador = new VerificadorRecursos();
        Cenario cenario = new Cenario();
        Programa invalido = Ast.programa(List.of(
                recurso(4, Base.SAIDA_DIGITAL, 15, "led", Pino.Tipo.DIGITAL, 21, "13", Optional.empty())),
                List.of(), List.of(), Ast.bloco(), Ast.bloco());
        ResultadoNomes nomes = cenario.nomes(invalido);

        assertEquals(verificador.verificar(invalido, nomes, VerificadorTipos.sessao(nomes)),
                verificador.verificar(invalido, nomes, VerificadorTipos.sessao(nomes)));
        assertTrue(verificador.verificar(Ast.programaVazio(), ResultadoNomes.vazio(),
                VerificadorTipos.sessao(ResultadoNomes.vazio())).semErros());
    }

    @Test
    void rejeitaArgumentosNulos() {
        VerificadorRecursos verificador = new VerificadorRecursos();
        ResultadoNomes vazio = ResultadoNomes.vazio();
        Sessao sessao = VerificadorTipos.sessao(vazio);

        assertThrows(NullPointerException.class, () -> verificador.verificar(null, vazio, sessao));
        assertThrows(NullPointerException.class, () -> verificador.verificar(Ast.programaVazio(), null, sessao));
        assertThrows(NullPointerException.class, () -> verificador.verificar(Ast.programaVazio(), vazio, null));
    }
}
