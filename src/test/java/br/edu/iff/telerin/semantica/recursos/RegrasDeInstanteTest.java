package br.edu.iff.telerin.semantica.recursos;

import static br.edu.iff.telerin.ast.Ast.em;
import static br.edu.iff.telerin.semantica.recursos.Cenario.bloco;
import static br.edu.iff.telerin.semantica.recursos.Cenario.instanteGlobal;
import static br.edu.iff.telerin.semantica.recursos.Cenario.mensagens;
import static br.edu.iff.telerin.semantica.recursos.Cenario.programa;
import static br.edu.iff.telerin.semantica.recursos.Cenario.serial;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.ast.Ast;
import br.edu.iff.telerin.ast.Atribuicao;
import br.edu.iff.telerin.ast.Binaria;
import br.edu.iff.telerin.ast.Bloco;
import br.edu.iff.telerin.ast.Chamada;
import br.edu.iff.telerin.ast.ComandoChamada;
import br.edu.iff.telerin.ast.Condicional;
import br.edu.iff.telerin.ast.Declaracao;
import br.edu.iff.telerin.ast.Enquanto;
import br.edu.iff.telerin.ast.Espera;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.ast.Funcao;
import br.edu.iff.telerin.ast.Impressao;
import br.edu.iff.telerin.ast.Inteiro;
import br.edu.iff.telerin.ast.Interrupcao;
import br.edu.iff.telerin.ast.ItemBloco;
import br.edu.iff.telerin.ast.Leitura;
import br.edu.iff.telerin.ast.Nome;
import br.edu.iff.telerin.ast.Retorno;
import br.edu.iff.telerin.ast.TipoSimples.Base;
import br.edu.iff.telerin.ast.Variavel;
import br.edu.iff.telerin.ast.Duracao;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

// Instantes globais adiados (seções 22.2 e 18.2.6): a sequência inicial de minya.
class RegrasDeInstanteTest {

    private static final String INTERROMPIDA =
            "Instante global deve ser atribuído antes de qualquer outro comando de minya: ";
    private static final String LIDO = "Instante global lido antes de ser inicializado: ";
    private static final String CHAMADA = "Chamada de função do usuário antes de inicializar os instantes globais: ";
    private static final String NUNCA = "Instante global nunca recebe valor em minya: ";

    // f() é procedimento; g() devolve canat_min.
    private static final List<Funcao> FUNCOES = List.of(
            Ast.funcao(Ast.tipo(Base.VAZIO), "f", List.of(), Ast.bloco()),
            Ast.funcao(Ast.tipo(Base.BYTE), "g", List.of(), Ast.bloco(Ast.retorna(Ast.num(1)))));

    private static List<String> verificar(Cenario cenario, List<Declaracao> globais, Bloco minya) {
        return mensagens(cenario.verificar(programa(List.of(), globais, FUNCOES, minya, Ast.bloco())));
    }

    // Um instante global só, "inicio".
    private static List<String> comInicio(Cenario cenario, ItemBloco... itensDeMinya) {
        return verificar(cenario, List.of(instanteGlobal(2, "inicio")), bloco(3, itensDeMinya));
    }

    private static Leitura relogio(int linha, int coluna) {
        return new Leitura(em(linha, coluna), Leitura.Tipo.RELOGIO, Optional.empty());
    }

    // instante = valor;   o destino na coluna 5, o valor a partir da 14
    private static Atribuicao atribui(Cenario cenario, int linha, String instante, Expressao valor) {
        return new Atribuicao(em(linha, 5), cenario.uso(em(linha, 5), instante), valor);
    }

    // instante = lúmë_min;
    private static Atribuicao inicializa(Cenario cenario, int linha, String instante) {
        return atribui(cenario, linha, instante, relogio(linha, 14));
    }

    // lúmë_min - instante   com o instante lido na coluna 26
    private static Binaria relogioMenos(Cenario cenario, int linha, String instante) {
        return new Binaria(em(linha, 15), Binaria.Operador.SUBTRACAO, em(linha, 24),
                relogio(linha, 15),
                cenario.uso(em(linha, 26), instante));
    }

    private static Chamada chama(Cenario cenario, int linha, int coluna, String funcao) {
        return new Chamada(em(linha, coluna), cenario.uso(em(linha, coluna), funcao), List.of());
    }

    // canat x = 1;
    private static Variavel declaracao(int linha) {
        return new Variavel(em(linha, 5), Ast.tipo(Base.INTEIRO), Ast.id(em(linha, 11), "x"),
                Optional.of(Ast.num(1)));
    }

    // ---- sequência correta ----

    @Test
    void primeiraAtribuicaoNoInicioDeMinyaEAceita() {
        Cenario cenario = new Cenario();

        assertTrue(comInicio(cenario, inicializa(cenario, 4, "inicio")).isEmpty());
    }

    @Test
    void sequenciaComecaDepoisDoMinyaLambe() {
        Cenario cenario = new Cenario();

        assertTrue(comInicio(cenario, serial(4, "9600"), inicializa(cenario, 5, "inicio")).isEmpty());
    }

    @Test
    void valorPodeUsarInstanteJaInicializado() {
        Cenario cenario = new Cenario();
        List<Declaracao> globais = List.of(instanteGlobal(2, "a"), instanteGlobal(3, "b"));

        assertTrue(verificar(cenario, globais, bloco(4,
                inicializa(cenario, 5, "a"),
                atribui(cenario, 6, "b", relogioMenos(cenario, 6, "a")))).isEmpty());
    }

    @Test
    void atribuirOutraGlobalNaoQuebraASequencia() {
        Cenario cenario = new Cenario();
        Declaracao contador = Ast.var(Ast.tipo(Base.BYTE), "contador", Ast.num(0));

        assertTrue(verificar(cenario, List.of(instanteGlobal(2, "inicio"), contador), bloco(3,
                atribui(cenario, 4, "contador", Ast.num(1)),
                inicializa(cenario, 5, "inicio"))).isEmpty());
    }

    @Test
    void depoisDeCompletarAsChamadasEOsUsosSaoNormais() {
        Cenario cenario = new Cenario();

        assertTrue(comInicio(cenario,
                inicializa(cenario, 4, "inicio"),
                declaracao(5),
                new ComandoChamada(em(6, 5), chama(cenario, 6, 9, "f")),
                new Variavel(em(7, 5), Ast.tipo(Base.DURACAO), Ast.id(em(7, 11), "d"), Optional.of(relogioMenos(cenario, 7, "inicio"))),
                inicializa(cenario, 8, "inicio")).isEmpty());
    }

    @Test
    void semInstanteAdiadoMinyaNaoTemSequencia() {
        Cenario cenario = new Cenario();

        assertTrue(verificar(cenario, List.of(), bloco(3, declaracao(4),
                new ComandoChamada(em(5, 5), chama(cenario, 5, 9, "f")))).isEmpty());
    }

    @Test
    void instanteComInicializadorNaoEAdiado() {
        Cenario cenario = new Cenario();
        Variavel comValor = new Variavel(em(2, 1), Ast.tipo(Base.INSTANTE), Ast.id(em(2, 15), "inicio"),
                Optional.of(relogio(2, 25)));

        assertTrue(verificar(cenario, List.of(comValor), bloco(3, declaracao(4))).isEmpty());
    }

    // ---- leitura antes de iniciar (e33) ----

    @Test
    void instanteLidoAntesDeIniciarERejeitadoNoNomeLidoE33() {
        Cenario cenario = new Cenario();
        Variavel leDuracao = new Variavel(em(6, 5), Ast.tipo(Base.DURACAO), Ast.id(em(6, 11), "d"),
                Optional.of(relogioMenos(cenario, 6, "inicio")));

        assertEquals(List.of("6:26: " + LIDO + "inicio"),
                comInicio(cenario, leDuracao, inicializa(cenario, 7, "inicio")));
    }

    @Test
    void instanteLidoNoProprioValorDaPrimeiraAtribuicao() {
        Cenario cenario = new Cenario();

        assertEquals(List.of("4:26: " + LIDO + "inicio"),
                comInicio(cenario, atribui(cenario, 4, "inicio", relogioMenos(cenario, 4, "inicio"))));
    }

    @Test
    void instanteAindaPendenteNaoPodeSerLidoPeloOutro() {
        Cenario cenario = new Cenario();
        List<Declaracao> globais = List.of(instanteGlobal(2, "a"), instanteGlobal(3, "b"));

        assertEquals(List.of("5:26: " + LIDO + "b"), verificar(cenario, globais, bloco(4,
                atribui(cenario, 5, "a", relogioMenos(cenario, 5, "b")),
                inicializa(cenario, 6, "b"))));
    }

    @Test
    void leituraAninhadaEmControleDeFluxoTambemEFlagrada() {
        Cenario cenario = new Cenario();
        ItemBloco enquanto = new Enquanto(em(4, 5), Ast.bin(Binaria.Operador.MAIOR,
                relogioMenos(cenario, 4, "inicio"), Ast.num(0)), Ast.bloco());

        assertEquals(List.of("4:26: " + LIDO + "inicio"),
                comInicio(cenario, enquanto, inicializa(cenario, 5, "inicio")));
    }

    // ---- sequência interrompida ----

    @Test
    void declaracaoLocalAntesDaSequenciaInterrompe() {
        Cenario cenario = new Cenario();

        assertEquals(List.of("4:5: " + INTERROMPIDA + "inicio"),
                comInicio(cenario, declaracao(4), inicializa(cenario, 5, "inicio")));
    }

    @Test
    void qualquerOutroComandoAntesDaSequenciaInterrompe() {
        List<ItemBloco> interruptores = List.of(
                new Interrupcao(em(4, 5)),
                new Espera(em(4, 5), new Duracao(em(4, 20), new Inteiro(em(4, 25), "1"), new Inteiro(em(4, 28), "2"))),
                new Retorno(em(4, 5), Optional.empty()),
                new Enquanto(em(4, 5), Ast.logico(true), Ast.bloco()));
        for (ItemBloco interruptor : interruptores) {
            Cenario cenario = new Cenario();

            assertEquals(List.of("4:5: " + INTERROMPIDA + "inicio"),
                    comInicio(cenario, interruptor, inicializa(cenario, 5, "inicio")),
                    "interruptor: " + interruptor.getClass().getSimpleName());
        }
    }

    @Test
    void impressaoDepoisDoMinyaLambeAindaInterrompe() {
        Cenario cenario = new Cenario();

        assertEquals(List.of("5:5: " + INTERROMPIDA + "inicio"),
                comInicio(cenario, serial(4, "9600"),
                        new Impressao(em(5, 5), Impressao.Modo.IMPRIME, Ast.num(1)),
                        inicializa(cenario, 6, "inicio")));
    }

    @Test
    void atribuicaoDentroDeCondicionalNaoEIncondicional() {
        Cenario cenario = new Cenario();
        ItemBloco condicional = new Condicional(em(4, 5), Ast.logico(true), Optional.empty(),
                bloco(4, inicializa(cenario, 5, "inicio")), Optional.empty());

        // O destino da atribuição aninhada é escrita, não leitura: só a interrupção é apontada.
        assertEquals(List.of("4:5: " + INTERROMPIDA + "inicio"), comInicio(cenario, condicional));
    }

    @Test
    void mensagemDaInterrupcaoListaSoOsQueFaltam() {
        Cenario cenario = new Cenario();
        List<Declaracao> globais = List.of(instanteGlobal(2, "a"), instanteGlobal(3, "b"), instanteGlobal(4, "c"));

        assertEquals(List.of("6:5: " + INTERROMPIDA + "b, c"), verificar(cenario, globais, bloco(5,
                inicializa(cenario, 5, "a"), declaracao(6), inicializa(cenario, 7, "b"))));
    }

    // ---- chamadas do usuário ----

    @Test
    void chamadaNoValorDaSequenciaERejeitadaMasCompletaAAtribuicao() {
        Cenario cenario = new Cenario();

        assertEquals(List.of("4:14: " + CHAMADA + "g"),
                comInicio(cenario, atribui(cenario, 4, "inicio", chama(cenario, 4, 14, "g"))));
    }

    @Test
    void chamadaComoComandoAntesDeCompletarERejeitadaSemMensagemDeInterrupcao() {
        Cenario cenario = new Cenario();
        ItemBloco chamada = new ComandoChamada(em(4, 5), chama(cenario, 4, 9, "f"));

        assertEquals(List.of("4:9: " + CHAMADA + "f"),
                comInicio(cenario, chamada, inicializa(cenario, 5, "inicio")));
    }

    @Test
    void chamadaDentroDeExpressaoDoValorTambemEFlagrada() {
        Cenario cenario = new Cenario();
        Expressao valor = Ast.bin(Binaria.Operador.SOMA, relogio(4, 14), chama(cenario, 4, 25, "g"));

        assertEquals(List.of("4:25: " + CHAMADA + "g"),
                comInicio(cenario, atribui(cenario, 4, "inicio", valor)));
    }

    // ---- nunca iniciado ----

    @Test
    void minyaVaziaComInstanteAdiadoNuncaIniciaOInstante() {
        Cenario cenario = new Cenario();

        assertEquals(List.of("2:15: " + NUNCA + "inicio"), comInicio(cenario));
    }

    @Test
    void soOMinyaLambeNaoIniciaOInstante() {
        Cenario cenario = new Cenario();

        assertEquals(List.of("2:15: " + NUNCA + "inicio"), comInicio(cenario, serial(4, "9600")));
    }

    @Test
    void sequenciaDeOutrasAtribuicoesSemOInstanteTambemNaoInicia() {
        Cenario cenario = new Cenario();
        Declaracao contador = Ast.var(Ast.tipo(Base.BYTE), "contador", Ast.num(0));

        assertEquals(List.of("2:15: " + NUNCA + "inicio"), verificar(cenario,
                List.of(instanteGlobal(2, "inicio"), contador),
                bloco(3, atribui(cenario, 4, "contador", Ast.num(1)))));
    }

    @Test
    void atribuirOInstanteSoEmFuncaoNaoBasta() {
        Cenario cenario = new Cenario();
        Funcao inicia = Ast.funcao(Ast.tipo(Base.VAZIO), "inicia", List.of(),
                Ast.bloco(inicializa(cenario, 9, "inicio")));

        assertEquals(List.of("2:15: " + NUNCA + "inicio"), mensagens(cenario.verificar(programa(
                List.of(), List.of(instanteGlobal(2, "inicio")), List.of(inicia), bloco(3), Ast.bloco()))));
    }

    @Test
    void destinoSemVinculoSuspendeAVerificacaoDaSequenciaSemMensagens() {
        // Sem o vínculo da passada de nomes não dá para saber se o destino é o instante: nada é
        // dito (nem "nunca recebe valor" nem "interrompida"); o nome sem vínculo já é erro de nomes.
        Cenario cenario = new Cenario();
        ItemBloco atribuicao = new Atribuicao(em(4, 5), new Nome(em(4, 5), "inicio"), relogio(4, 14));

        assertEquals(List.of(), comInicio(cenario, atribuicao));
        assertEquals(List.of(), comInicio(cenario, atribuicao, declaracao(5)));
    }

    @Test
    void usoProibidoNoValorContinuaSendoReportadoMesmoComDestinoSemVinculo() {
        Cenario cenario = new Cenario();
        ItemBloco atribuicao = new Atribuicao(em(4, 5), new Nome(em(4, 5), "inicio"),
                chama(cenario, 4, 14, "g"));

        assertEquals(List.of("4:14: " + CHAMADA + "g"), comInicio(cenario, atribuicao));
    }
}
