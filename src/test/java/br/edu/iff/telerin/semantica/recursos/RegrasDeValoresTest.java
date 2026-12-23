package br.edu.iff.telerin.semantica.recursos;

import static br.edu.iff.telerin.ast.Ast.em;
import static br.edu.iff.telerin.semantica.recursos.Cenario.bloco;
import static br.edu.iff.telerin.semantica.recursos.Cenario.inteiroEm;
import static br.edu.iff.telerin.semantica.recursos.Cenario.mensagens;
import static br.edu.iff.telerin.semantica.recursos.Cenario.nivelEm;
import static br.edu.iff.telerin.semantica.recursos.Cenario.programa;
import static br.edu.iff.telerin.semantica.recursos.Cenario.recurso;
import static br.edu.iff.telerin.semantica.recursos.Cenario.serial;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.ast.Ast;
import br.edu.iff.telerin.ast.Binaria;
import br.edu.iff.telerin.ast.Bloco;
import br.edu.iff.telerin.ast.Chamada;
import br.edu.iff.telerin.ast.Duracao;
import br.edu.iff.telerin.ast.Enquanto;
import br.edu.iff.telerin.ast.EscritaRecurso;
import br.edu.iff.telerin.ast.Espera;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.ast.Funcao;
import br.edu.iff.telerin.ast.Impressao;
import br.edu.iff.telerin.ast.Inteiro;
import br.edu.iff.telerin.ast.ItemBloco;
import br.edu.iff.telerin.ast.Leitura;
import br.edu.iff.telerin.ast.ListaVetor;
import br.edu.iff.telerin.ast.Literal;
import br.edu.iff.telerin.ast.Pino;
import br.edu.iff.telerin.ast.Posicao;
import br.edu.iff.telerin.ast.Programa;
import br.edu.iff.telerin.ast.TipoSimples.Base;
import br.edu.iff.telerin.ast.Unaria;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipo.Vetor;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

// O valor de car_duimë, car_duinë, lúmë_dammë, pet, pet_lanca e pet_min: o tipo vem da sessão da
// passada de tipos (exigir com o tipo esperado como contexto) e cada valor é tipado uma só vez.
class RegrasDeValoresTest {

    private static final Posicao VALOR = em(10, 19);
    private static final Posicao RECURSO = em(10, 40);

    // Um comando montado com o Cenario do próprio teste (os nomes ligados moram nele).
    private interface Comando extends Function<Cenario, ItemBloco> {
    }

    // ---- montagem ----

    // Recursos led (leper_car), motor (duinë_car), botao e sensor; minya com a serial.
    private static Programa programaCom(Bloco vola, Bloco minya, List<Funcao> funcoes) {
        return programa(List.of(
                        recurso(2, Base.SAIDA_DIGITAL, "led", Pino.Tipo.DIGITAL, "13", nivelEm(2, false)),
                        recurso(3, Base.SAIDA_PWM, "motor", Pino.Tipo.DIGITAL, "3", inteiroEm(3, "0")),
                        recurso(4, Base.ENTRADA_DIGITAL, "botao", Pino.Tipo.DIGITAL, "2"),
                        recurso(5, Base.ENTRADA_ANALOGICA, "sensor", Pino.Tipo.ANALOGICO, "0")),
                List.of(), funcoes, minya, vola);
    }

    // Mensagens de um único comando na vola.
    private static List<String> com(Comando comando) {
        Cenario cenario = new Cenario();
        Programa programa = programaCom(bloco(9, comando.apply(cenario)), bloco(5, serial(6, "9600")), List.of());
        return mensagens(cenario.verificar(programa));
    }

    private static void rejeita(String mensagem, Comando comando) {
        assertEquals(List.of(VALOR + ": " + mensagem), com(comando), mensagem);
    }

    private static void aceita(Comando comando) {
        assertEquals(List.of(), com(comando));
    }

    private static Comando carDuime(Expressao valor) {
        return cenario -> new EscritaRecurso(em(10, 5), EscritaRecurso.Modo.DIGITAL, valor,
                cenario.uso(RECURSO, "led"));
    }

    private static Comando carDuine(Expressao valor) {
        return cenario -> new EscritaRecurso(em(10, 5), EscritaRecurso.Modo.PWM, valor,
                cenario.uso(RECURSO, "motor"));
    }

    private static Comando pet(Expressao valor) {
        return cenario -> new Impressao(em(10, 5), Impressao.Modo.IMPRIME, valor);
    }

    private static Comando petLanca(Expressao valor) {
        return cenario -> new Impressao(em(10, 5), Impressao.Modo.IMPRIME_LINHA, valor);
    }

    private static Comando petMin(Expressao valor) {
        return cenario -> new Impressao(em(10, 5), Impressao.Modo.ESCREVE_BYTE, valor);
    }

    private static Comando lumeDamme(Expressao valor) {
        return cenario -> new Espera(em(10, 5), valor);
    }


    private static Literal literal(Literal.Categoria categoria, String lexema) {
        return new Literal(VALOR, categoria, lexema);
    }

    private static Literal inteiro(String lexema) {
        return literal(Literal.Categoria.INTEIRO, lexema);
    }

    private static Literal real(String lexema) {
        return literal(Literal.Categoria.REAL, lexema);
    }

    private static Expressao soma(Expressao a, Expressao b) {
        return new Binaria(VALOR, Binaria.Operador.SOMA, em(10, 23), a, b);
    }

    private static Duracao duracao(int numerador, int denominador) {
        return new Duracao(VALOR, new Inteiro(em(10, 24), String.valueOf(numerador)),
                new Inteiro(em(10, 27), String.valueOf(denominador)));
    }

    // ---- car_duimë: duimë_dammë ----

    @Test
    void carDuimeAceitaNivel() {
        aceita(carDuime(literal(Literal.Categoria.ALTO, "duimë")));
        aceita(carDuime(literal(Literal.Categoria.BAIXO, "dammë")));
    }

    @Test
    void carDuimeRejeitaLogicoInteiroERealNoValor() {
        rejeita("Tipos incompatíveis: esperado duimë_dammë recebido né_lambë",
                carDuime(literal(Literal.Categoria.VERDADEIRO, "né")));
        rejeita("Tipos incompatíveis: esperado duimë_dammë recebido canat", carDuime(inteiro("1")));
        rejeita("Tipos incompatíveis: esperado duimë_dammë recebido duinë", carDuime(real("0.5")));
    }

    // ---- car_duinë: canat_min ----

    @Test
    void carDuineAceitaCanatMinDe0A255ComNumeralAdotandoOTipo() {
        aceita(carDuine(inteiro("0")));
        aceita(carDuine(inteiro("255")));
        aceita(carDuine(inteiro("0xFF")));
        // 100 + 100 é calculada já em canat_min (8 bits): 200 cabe
        aceita(carDuine(soma(Ast.num(100), Ast.num(100))));
    }

    @Test
    void carDuineAceitaVariavelCanatMin() {
        aceita(cenario -> carDuine(cenario.usoLocal(VALOR, "intensidade", TipoInteiro.CANAT_MIN)).apply(cenario));
    }

    @Test
    void carDuineRejeita256ComUmaMensagem() {
        rejeita("Valor fora da faixa de canat_min: 256", carDuine(inteiro("256")));
    }

    @Test
    void carDuineRejeitaAdicaoQueEstouraCanatMinComUmaMensagem() {
        List<String> problemas = com(carDuine(soma(Ast.num(255), Ast.num(1))));

        assertEquals(1, problemas.size(), problemas.toString());
        // o estouro da soma aponta o operador (10:23), não o início do valor (10:19)
        assertTrue(problemas.get(0).startsWith(em(10, 23) + ": Valor fora da faixa de canat_min: 256"),
                problemas.get(0));
    }

    @Test
    void carDuineRejeitaOutrosTipos() {
        rejeita("Tipos incompatíveis: esperado canat_min recebido né_lambë",
                carDuine(literal(Literal.Categoria.FALSO, "aba_né")));
        rejeita("Tipos incompatíveis: esperado canat_min recebido duinë", carDuine(real("0.5")));
        rejeita("Tipos incompatíveis: esperado canat_min recebido duimë_dammë",
                carDuine(literal(Literal.Categoria.ALTO, "duimë")));
    }

    @Test
    void carDuineRejeitaCanatDeOutraLargura() {
        rejeita("Tipos incompatíveis: esperado canat_min recebido canat",
                cenario -> carDuine(cenario.usoLocal(VALOR, "total", TipoInteiro.CANAT)).apply(cenario));
    }

    @Test
    void carDuineRejeitaValorNegativoComUmaMensagem() {
        List<String> problemas = com(carDuine(new Unaria(VALOR, Unaria.Operador.MENOS, Ast.num(em(10, 20), "1"))));

        assertEquals(1, problemas.size(), problemas.toString());
        assertTrue(problemas.get(0).startsWith(VALOR + ": "), problemas.get(0));
    }

    // ---- lúmë_dammë: lúmë ----

    @Test
    void lumeDammeAceitaDuracaoEmMilissegundosInteiros() {
        aceita(lumeDamme(duracao(1, 100)));
        aceita(lumeDamme(duracao(1, 1)));
    }

    @Test
    void e23LumeDammeRejeitaDuracaoNaoInteiraComAMensagemDaPassadaDeTipos() {
        rejeita("Duração inválida: lúmë(1, 3)", lumeDamme(duracao(1, 3)));
    }

    @Test
    void lumeDammeRejeitaInteiroENivel() {
        rejeita("Tipos incompatíveis: esperado lúmë recebido canat", lumeDamme(inteiro("5")));
        rejeita("Tipos incompatíveis: esperado lúmë recebido duimë_dammë",
                lumeDamme(literal(Literal.Categoria.ALTO, "duimë")));
    }

    // ---- pet_min: canat_min, como o byte bruto ----

    @Test
    void petMinAceitaNumeralQueNasceCanatMin() {
        // 65 só passa se o numeral foi tipado já com o contexto canat_min (primeiro contexto vence)
        aceita(petMin(inteiro("65")));
    }

    @Test
    void petMinRejeita300ETexto() {
        rejeita("Valor fora da faixa de canat_min: 300", petMin(inteiro("300")));
        rejeita("Tipos incompatíveis: esperado canat_min recebido lambë",
                petMin(literal(Literal.Categoria.TEXTO, "\"A\"")));
    }

    // ---- pet e pet_lanca: o que a seção 22.5 manda imprimir ----

    @Test
    void petImprimeInteirosTextoLogicosNiveisDuracoesEReais() {
        aceita(pet(inteiro("1")));
        aceita(petLanca(inteiro("10")));
        aceita(pet(literal(Literal.Categoria.TEXTO, "\"Ola\"")));
        aceita(pet(literal(Literal.Categoria.VERDADEIRO, "né")));
        aceita(pet(literal(Literal.Categoria.FALSO, "aba_né")));
        aceita(petLanca(literal(Literal.Categoria.ALTO, "duimë")));
        aceita(petLanca(duracao(1, 100)));
        aceita(pet(real("22.0")));
    }

    @Test
    void petImprimeVariavelCanatMinELeiturasDigitalEAnalogica() {
        aceita(cenario -> pet(cenario.usoLocal(VALOR, "x", TipoInteiro.CANAT_MIN)).apply(cenario));
        aceita(cenario -> pet(new Leitura(VALOR, Leitura.Tipo.ANALOGICA,
                Optional.of(cenario.uso(RECURSO, "sensor")))).apply(cenario));
        aceita(cenario -> pet(new Leitura(VALOR, Leitura.Tipo.DIGITAL,
                Optional.of(cenario.uso(RECURSO, "botao")))).apply(cenario));
    }

    @Test
    void petRejeitaInstanteEOpcionalNaPosicaoDoValor() {
        rejeita("Tipo não imprimível: lúmë<lúmë_min>",
                pet(new Leitura(VALOR, Leitura.Tipo.RELOGIO, Optional.empty())));
        rejeita("Tipo não imprimível: mapa_min",
                petLanca(new Leitura(VALOR, Leitura.Tipo.SERIAL, Optional.empty())));
    }

    @Test
    void petRejeitaVetorERecurso() {
        rejeita("Tipo não imprimível: [canat; 3]",
                cenario -> pet(cenario.usoLocal(VALOR, "v", new Vetor(TipoInteiro.CANAT, 3))).apply(cenario));
        rejeita("Tipo não imprimível: leper_car", cenario -> pet(cenario.uso(VALOR, "led")).apply(cenario));
    }

    @Test
    void petRejeitaProcedimentoPorqueNaoTemResultado() {
        // enquanto a passada de comandos não rejeita o procedimento dentro da expressão, quem avisa é esta regra
        rejeita("Tipo não imprimível: aba_car", cenario -> pet(
                new Chamada(VALOR, cenario.usoDeProcedimento(VALOR, "mostrar"), List.of())).apply(cenario));
    }

    @Test
    void petDeListaVetorialTemSoAMensagemDaPassadaDeTipos() {
        // seção 22.8: "ela pet [1, 2];" não define um tipo imprimível, e quem diz isso é a lista
        rejeita("Lista vetorial sem tipo esperado",
                pet(new ListaVetor(VALOR, List.of(Ast.num(1), Ast.num(2)))));
    }

    // ---- sem cascata ----

    @Test
    void valorQueJaEErroNaoGeraSegundaMensagem() {
        Cenario cenario = new Cenario();
        Expressao ruim = cenario.usoLocal(VALOR, "ruim", Basico.ERRO);
        Bloco vola = bloco(9, carDuime(ruim).apply(cenario), carDuine(ruim).apply(cenario),
                lumeDamme(ruim).apply(cenario), pet(ruim).apply(cenario), petLanca(ruim).apply(cenario),
                petMin(ruim).apply(cenario));

        assertEquals(List.of(), mensagens(cenario.verificar(programaCom(vola, bloco(5, serial(6, "9600")), List.of()))));
    }

    @Test
    void operandoComErroNoValorDaUmaMensagemSo() {
        List<String> problemas = com(carDuine(soma(Ast.num(1), literal(Literal.Categoria.VERDADEIRO, "né"))));

        assertEquals(1, problemas.size(), problemas.toString());
    }

    // ---- por onde o percurso passa ----

    @Test
    void acharComandosEmMinyaEmFuncaoNuncaChamadaEEmBlocoAninhado() {
        Cenario cenario = new Cenario();
        ItemBloco naMinya = carDuime(inteiro("1")).apply(cenario);
        ItemBloco naFuncao = lumeDamme(inteiro("2")).apply(cenario);
        ItemBloco aninhado = petMin(inteiro("300")).apply(cenario);
        Funcao f = Ast.funcao(Ast.tipo(Base.VAZIO), "f", List.of(), bloco(8, naFuncao));
        Programa programa = programaCom(
                bloco(9, new Enquanto(em(11, 5), Ast.logico(true), bloco(12, aninhado))),
                bloco(5, serial(6, "9600"), naMinya), List.of(f));

        assertEquals(List.of(
                        VALOR + ": Tipos incompatíveis: esperado duimë_dammë recebido canat",
                        VALOR + ": Tipos incompatíveis: esperado lúmë recebido canat",
                        VALOR + ": Valor fora da faixa de canat_min: 300"),
                mensagens(cenario.verificar(programa)));
    }
}
