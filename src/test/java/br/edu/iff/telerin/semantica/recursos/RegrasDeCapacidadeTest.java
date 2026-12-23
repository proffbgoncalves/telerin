package br.edu.iff.telerin.semantica.recursos;

import static br.edu.iff.telerin.ast.Ast.em;
import static br.edu.iff.telerin.semantica.recursos.Cenario.bloco;
import static br.edu.iff.telerin.semantica.recursos.Cenario.inteiroEm;
import static br.edu.iff.telerin.semantica.recursos.Cenario.mensagens;
import static br.edu.iff.telerin.semantica.recursos.Cenario.nivelEm;
import static br.edu.iff.telerin.semantica.recursos.Cenario.programa;
import static br.edu.iff.telerin.semantica.recursos.Cenario.recurso;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.ast.Ast;
import br.edu.iff.telerin.ast.Binaria;
import br.edu.iff.telerin.ast.Chamada;
import br.edu.iff.telerin.ast.ComandoChamada;
import br.edu.iff.telerin.ast.Declaracao;
import br.edu.iff.telerin.ast.EscritaRecurso;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.ast.Funcao;
import br.edu.iff.telerin.ast.ItemBloco;
import br.edu.iff.telerin.ast.Leitura;
import br.edu.iff.telerin.ast.Nome;
import br.edu.iff.telerin.ast.Para;
import br.edu.iff.telerin.ast.Pino;
import br.edu.iff.telerin.ast.Recurso;
import br.edu.iff.telerin.ast.TipoSimples.Base;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

// O que cada operação exige do recurso (e14) e a capacidade dos argumentos de recurso.
class RegrasDeCapacidadeTest {

    // led, botao, pull, sensor e motor: um recurso de cada capacidade, todos válidos.
    private static final List<Recurso> RECURSOS = List.of(
            recurso(1, Base.SAIDA_DIGITAL, "led", Pino.Tipo.DIGITAL, "13", nivelEm(1, false)),
            recurso(2, Base.ENTRADA_DIGITAL, "botao", Pino.Tipo.DIGITAL, "2"),
            recurso(3, Base.ENTRADA_PULLUP, "pull", Pino.Tipo.DIGITAL, "4"),
            recurso(4, Base.ENTRADA_ANALOGICA, "sensor", Pino.Tipo.ANALOGICO, "0"),
            recurso(5, Base.SAIDA_PWM, "motor", Pino.Tipo.DIGITAL, "3", inteiroEm(5, "0")));

    private static List<String> naVola(Cenario cenario, ItemBloco... itens) {
        return mensagens(cenario.verificar(
                programa(RECURSOS, List.of(), List.of(), Ast.bloco(), bloco(8, itens))));
    }

    private static List<String> comFuncoes(Cenario cenario, List<Funcao> funcoes, ItemBloco... itensDaVola) {
        return mensagens(cenario.verificar(
                programa(RECURSOS, List.of(), funcoes, Ast.bloco(), bloco(8, itensDaVola))));
    }

    // ela car_duimë / car_duinë valor han recurso;   o nome do recurso na coluna 31 da linha 10
    private static EscritaRecurso escrita(Cenario cenario, EscritaRecurso.Modo modo, String recurso) {
        Expressao valor = modo == EscritaRecurso.Modo.DIGITAL ? Ast.nivel(true) : Ast.num(1);
        return new EscritaRecurso(em(10, 5), modo, valor, cenario.uso(em(10, 31), recurso));
    }

    private static Expressao leitura(Cenario cenario, Leitura.Tipo tipo, String recurso) {
        return new Leitura(em(11, 20), tipo, Optional.of(cenario.uso(em(11, 31), recurso)));
    }

    private static ItemBloco le(Expressao leitura) {
        return Ast.var(Ast.tipo(Base.BYTE), "v", leitura);
    }

    // ---- escrita ----

    @Test
    void escritaDigitalSoServeASaidaDigital() {
        Cenario cenario = new Cenario();

        assertTrue(naVola(cenario, escrita(cenario, EscritaRecurso.Modo.DIGITAL, "led")).isEmpty());
    }

    @Test
    void escritaDigitalEmEntradaERejeitadaNoNomeDoRecursoE14() {
        Cenario cenario = new Cenario();

        assertEquals(List.of("10:31: Recurso inadequado para car_duimë: botao é leper_mapa, exige leper_car"),
                naVola(cenario, escrita(cenario, EscritaRecurso.Modo.DIGITAL, "botao")));
    }

    @Test
    void escritaDigitalRejeitaCadaCapacidadeQueNaoESaidaDigital() {
        String[][] casos = {
                {"pull", "leper_duimë"}, {"sensor", "duinë_mapa"}, {"motor", "duinë_car"}};
        for (String[] caso : casos) {
            Cenario cenario = new Cenario();

            assertEquals(List.of("10:31: Recurso inadequado para car_duimë: " + caso[0] + " é " + caso[1]
                            + ", exige leper_car"),
                    naVola(cenario, escrita(cenario, EscritaRecurso.Modo.DIGITAL, caso[0])));
        }
    }

    @Test
    void escritaPwmSoServeADuineCar() {
        Cenario cenario = new Cenario();

        assertTrue(naVola(cenario, escrita(cenario, EscritaRecurso.Modo.PWM, "motor")).isEmpty());
        assertEquals(List.of("10:31: Recurso inadequado para car_duinë: led é leper_car, exige duinë_car"),
                naVola(cenario, escrita(cenario, EscritaRecurso.Modo.PWM, "led")));
    }

    // ---- leitura ----

    @Test
    void leituraDigitalAceitaEntradaEEntradaComPullup() {
        Cenario cenario = new Cenario();

        assertTrue(naVola(cenario,
                le(leitura(cenario, Leitura.Tipo.DIGITAL, "botao")),
                le(leitura(cenario, Leitura.Tipo.DIGITAL, "pull"))).isEmpty());
    }

    @Test
    void leituraDigitalRejeitaSaidaEEntradaAnalogica() {
        Cenario cenario = new Cenario();

        assertEquals(List.of(
                        "11:31: Recurso inadequado para mapa_duimë: led é leper_car, exige leper_mapa ou leper_duimë",
                        "11:31: Recurso inadequado para mapa_duimë: sensor é duinë_mapa, exige leper_mapa ou leper_duimë"),
                naVola(cenario,
                        le(leitura(cenario, Leitura.Tipo.DIGITAL, "led")),
                        le(leitura(cenario, Leitura.Tipo.DIGITAL, "sensor"))));
    }

    @Test
    void leituraAnalogicaSoServeAEntradaAnalogica() {
        Cenario cenario = new Cenario();

        assertTrue(naVola(cenario, le(leitura(cenario, Leitura.Tipo.ANALOGICA, "sensor"))).isEmpty());
        assertEquals(List.of("11:31: Recurso inadequado para mapa_duinë: botao é leper_mapa, exige duinë_mapa"),
                naVola(cenario, le(leitura(cenario, Leitura.Tipo.ANALOGICA, "botao"))));
    }

    @Test
    void leituraSemRecursoNaoTemCapacidadeParaConferir() {
        Cenario cenario = new Cenario();
        ItemBloco minya = Cenario.serial(2, "9600");
        ItemBloco leSerial = le(new Leitura(em(11, 20), Leitura.Tipo.SERIAL, Optional.empty()));
        ItemBloco leRelogio = le(new Leitura(em(12, 20), Leitura.Tipo.RELOGIO, Optional.empty()));

        assertTrue(mensagens(cenario.verificar(programa(RECURSOS, List.of(), List.of(),
                bloco(1, minya), bloco(8, leSerial, leRelogio)))).isEmpty());
    }

    @Test
    void leituraDentroDeCondicaoDeLacoEEncontrada() {
        Cenario cenario = new Cenario();
        Expressao condicao = Ast.bin(Binaria.Operador.IGUAL,
                leitura(cenario, Leitura.Tipo.ANALOGICA, "led"), Ast.num(0));
        ItemBloco para = new Para(em(9, 5), Optional.empty(), Optional.of(condicao), Optional.empty(), Ast.bloco());

        assertEquals(1, naVola(cenario, para).size());
    }

    // ---- nomes que a passada de nomes decide ----

    @Test
    void nomeSemVinculoOuQueNaoERecursoNaoGeraErroAqui() {
        Cenario cenario = new Cenario();
        Declaracao variavel = Ast.var(Ast.tipo(Base.BYTE), "v", Ast.num(0));
        ItemBloco escreveEmVariavel = new EscritaRecurso(em(10, 5), EscritaRecurso.Modo.DIGITAL,
                Ast.nivel(true), cenario.uso(em(10, 31), "v"));
        ItemBloco escreveEmDesconhecido = new EscritaRecurso(em(11, 5), EscritaRecurso.Modo.DIGITAL,
                Ast.nivel(true), new Nome(em(11, 31), "fantasma"));

        assertEquals(List.of(), mensagens(cenario.verificar(programa(RECURSOS, List.of(variavel), List.of(),
                Ast.bloco(), bloco(8, escreveEmVariavel, escreveEmDesconhecido)))));
    }

    // ---- parâmetros de capacidade ----

    // car aba_car ajustar(duinë_car saida, canat_min intensidade) cava { ela car_duinë intensidade han saida; }
    private static Funcao ajustar(Cenario cenario) {
        ItemBloco corpo = new EscritaRecurso(em(20, 5), EscritaRecurso.Modo.PWM,
                cenario.usoDeParametro(em(20, 20), "ajustar", "intensidade"),
                cenario.usoDeParametro(em(20, 40), "ajustar", "saida"));
        return Ast.funcao(Ast.tipo(Base.VAZIO), "ajustar",
                List.of(Ast.param(Ast.tipo(Base.SAIDA_PWM), "saida"), Ast.param(Ast.tipo(Base.BYTE), "intensidade")),
                bloco(19, corpo));
    }

    // ela ajustar(primeiro, 1);   o primeiro argumento na coluna 17 da linha 12
    private static ItemBloco chamaAjustar(Cenario cenario, Expressao primeiro) {
        return new ComandoChamada(em(12, 5), new Chamada(em(12, 9), cenario.uso(em(12, 9), "ajustar"),
                List.of(primeiro, Ast.num(em(12, 24), "1"))));
    }

    @Test
    void argumentoDeMesmaCapacidadeEAceitoEOParametroUsadoDentroDaFuncaoTambem() {
        Cenario cenario = new Cenario();

        assertTrue(comFuncoes(cenario, List.of(ajustar(cenario)),
                chamaAjustar(cenario, cenario.uso(em(12, 17), "motor"))).isEmpty());
    }

    @Test
    void argumentoDeOutraCapacidadeERejeitadoNoArgumento() {
        Cenario cenario = new Cenario();

        assertEquals(List.of("12:17: Parâmetro saida exige duinë_car, mas led é leper_car"),
                comFuncoes(cenario, List.of(ajustar(cenario)),
                        chamaAjustar(cenario, cenario.uso(em(12, 17), "led"))));
    }

    @Test
    void argumentoQueNaoENomeERejeitado() {
        String mensagem = "Argumento do parâmetro saida deve ser o nome de um recurso duinë_car";
        Expressao[] naoNomes = {
                Ast.num(em(12, 17), "5"),
                new Chamada(em(12, 17), new Nome(em(12, 17), "g"), List.of()),
                new Binaria(em(12, 17), Binaria.Operador.SOMA, em(12, 19),
                        Ast.num(1), Ast.num(2))};
        for (Expressao argumento : naoNomes) {
            Cenario cenario = new Cenario();

            assertEquals(List.of("12:17: " + mensagem),
                    comFuncoes(cenario, List.of(ajustar(cenario)), chamaAjustar(cenario, argumento)));
        }
    }

    @Test
    void argumentoQueEVariavelOuConstanteNaoERecurso() {
        Cenario cenario = new Cenario();
        Declaracao global = Ast.var(Ast.tipo(Base.BYTE), "total", Ast.num(0));

        assertEquals(List.of("12:17: Argumento do parâmetro saida deve ser o nome de um recurso duinë_car"),
                mensagens(cenario.verificar(programa(RECURSOS, List.of(global), List.of(ajustar(cenario)),
                        Ast.bloco(), bloco(8, chamaAjustar(cenario, cenario.uso(em(12, 17), "total")))))));
    }

    @Test
    void argumentoSemVinculoEIgnorado() {
        Cenario cenario = new Cenario();

        assertTrue(comFuncoes(cenario, List.of(ajustar(cenario)),
                chamaAjustar(cenario, new Nome(em(12, 17), "fantasma"))).isEmpty());
    }

    @Test
    void parametroDeCapacidadePassadoAdianteTemASuaCapacidadeConferida() {
        Cenario cenario = new Cenario();
        Funcao ok = repassa(cenario, "repassaPwm", Base.SAIDA_PWM);
        Funcao errada = repassa(cenario, "repassaDigital", Base.SAIDA_DIGITAL);

        assertEquals(List.of("21:19: Parâmetro saida exige duinë_car, mas s é leper_car"),
                comFuncoes(cenario, List.of(ajustar(cenario), ok, errada)));
    }

    // car aba_car nome(<base> s) cava { ela ajustar(s, 1); }   o argumento s na coluna 19 da linha 21
    private static Funcao repassa(Cenario cenario, String nome, Base base) {
        ItemBloco corpo = new ComandoChamada(em(21, 5), new Chamada(em(21, 9),
                cenario.uso(em(21, 9), "ajustar"),
                List.of(cenario.usoDeParametro(em(21, 19), nome, "s"), Ast.num(1))));
        return Ast.funcao(Ast.tipo(Base.VAZIO), nome, List.of(Ast.param(Ast.tipo(base), "s")), bloco(19, corpo));
    }

    @Test
    void chamadaEmExpressaoTambemEConferida() {
        Cenario cenario = new Cenario();
        // car canat_min ler(leper_mapa b) cava { auta 1; }   e   canat_min v = ler(led);
        Funcao ler = Ast.funcao(Ast.tipo(Base.BYTE), "ler", List.of(Ast.param(Ast.tipo(Base.ENTRADA_DIGITAL), "b")),
                bloco(19, Ast.retorna(Ast.num(1))));
        ItemBloco v = Ast.var(Ast.tipo(Base.BYTE), "v", new Chamada(em(12, 20), cenario.uso(em(12, 20), "ler"),
                List.of(cenario.uso(em(12, 24), "led"))));

        assertEquals(List.of("12:24: Parâmetro b exige leper_mapa, mas led é leper_car"),
                comFuncoes(cenario, List.of(ler), v));
    }

    @Test
    void parametrosDeDadosEAridadeNaoSaoAssuntoDeste() {
        Cenario cenario = new Cenario();
        Funcao ajustar = ajustar(cenario);
        ItemBloco semSegundo = new ComandoChamada(em(12, 5), new Chamada(em(12, 9), cenario.uso(em(12, 9), "ajustar"),
                List.of(cenario.uso(em(12, 17), "motor"))));
        ItemBloco comSobra = new ComandoChamada(em(13, 5), new Chamada(em(13, 9), cenario.uso(em(13, 9), "ajustar"),
                List.of(cenario.uso(em(13, 17), "motor"), cenario.uso(em(13, 24), "led"), Ast.num(3))));

        assertTrue(comFuncoes(cenario, List.of(ajustar), semSegundo, comSobra).isEmpty());
    }

    @Test
    void chamadaSemVinculoDaFuncaoNaoGeraErro() {
        Cenario cenario = new Cenario();
        ItemBloco chamada = new ComandoChamada(em(12, 5), new Chamada(em(12, 9), new Nome(em(12, 9), "fantasma"),
                List.of(Ast.num(em(12, 17), "5"))));

        assertTrue(naVola(cenario, chamada).isEmpty());
    }
}
