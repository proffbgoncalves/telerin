package br.edu.iff.telerin.ast;

import static br.edu.iff.telerin.ast.Ast.em;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ConstrucaoTest {

    // a = 1 + 2 * 3;   (a na coluna 1, números nas colunas 5, 9 e 13, operadores nas 7 e 11)
    private static Atribuicao atribuicaoComPrecedencia() {
        Literal um = Ast.num(em(1, 5), "1");
        Literal dois = Ast.num(em(1, 9), "2");
        Literal tres = Ast.num(em(1, 13), "3");
        Binaria produto = new Binaria(em(1, 9), Binaria.Operador.MULTIPLICACAO, em(1, 11), dois, tres);
        Binaria soma = new Binaria(em(1, 5), Binaria.Operador.SOMA, em(1, 7), um, produto);
        return new Atribuicao(em(1, 1), Ast.nome(em(1, 1), "a"), soma);
    }

    @Test
    void montaAPrecedenciaNaFormaDaArvore() {
        Atribuicao comando = atribuicaoComPrecedencia();

        Binaria soma = assertInstanceOf(Binaria.class, comando.valor());
        assertEquals(Binaria.Operador.SOMA, soma.operador());
        assertEquals(em(1, 5), soma.posicao());
        assertEquals(em(1, 7), soma.posicaoOperador());
        assertInstanceOf(Literal.class, soma.esquerda());
        Binaria produto = assertInstanceOf(Binaria.class, soma.direita());
        assertEquals(Binaria.Operador.MULTIPLICACAO, produto.operador());
        assertEquals(em(1, 9), produto.posicao());
        assertEquals(em(1, 11), produto.posicaoOperador());
        assertEquals(em(1, 13), produto.direita().posicao());
    }

    @Test
    void operadorDaCadeiaTemPosicaoPropriaMesmoComOperandoEsquerdoIgual() {
        // a + b + c: os dois nós começam em a, mas cada operador está numa coluna
        Binaria primeira = new Binaria(em(1, 1), Binaria.Operador.SOMA, em(1, 3),
                Ast.nome(em(1, 1), "a"), Ast.nome(em(1, 5), "b"));
        Binaria segunda = new Binaria(em(1, 1), Binaria.Operador.SOMA, em(1, 7),
                primeira, Ast.nome(em(1, 9), "c"));

        assertEquals(primeira.posicao(), segunda.posicao());
        assertEquals(em(1, 3), primeira.posicaoOperador());
        assertEquals(em(1, 7), segunda.posicaoOperador());
    }

    @Test
    void nomesDecompostosViramNfcMasMantemAPosicao() {
        String decomposto = "cafe\u0301";
        String composto = "caf\u00e9";

        assertEquals(composto, new Identificador(em(3, 7), decomposto).texto());
        assertEquals(composto, new Nome(em(4, 2), decomposto).texto());
        assertEquals(em(3, 7), new Identificador(em(3, 7), decomposto).posicao());
        assertEquals(new Nome(em(4, 2), composto), new Nome(em(4, 2), decomposto));
    }

    @Test
    void nosComOMesmoConteudoSaoIguais() {
        assertEquals(atribuicaoComPrecedencia(), atribuicaoComPrecedencia());
        assertNotSame(atribuicaoComPrecedencia(), atribuicaoComPrecedencia());
    }

    @Test
    void identificadorDeDeclaracaoTemPosicaoPropriaDoNome() {
        // canat limite = 10;   o tipo está na coluna 1, o nome na coluna 7
        Variavel variavel = new Variavel(em(2, 1), Ast.tipo(em(2, 1), TipoSimples.Base.INTEIRO),
                Ast.id(em(2, 7), "limite"), Optional.of(Ast.num(10)));

        assertEquals(em(2, 1), variavel.posicao());
        assertEquals(em(2, 7), variavel.nome().posicao());
    }

    @Test
    void guardaValoresInvalidosComoForamEscritos() {
        // Estes programas passam no lexer e no parser; quem rejeita é a semântica.
        TipoSimples largura7 = Ast.tipo(TipoSimples.Base.INTEIRO, "7");
        TipoVetor vazio = Ast.vetor(TipoSimples.Base.BYTE, "0");
        TipoVetor grande = Ast.vetor(TipoSimples.Base.BYTE, "300");
        Literal duzentosECinquentaESeis = Ast.num(256);
        TipoSimples larguraAbsurda = Ast.tipo(TipoSimples.Base.INTEIRO, "99999999999999999999");

        assertEquals("7", largura7.largura().orElseThrow().lexema());
        assertEquals(0, vazio.tamanho().valor().intValueExact());
        assertEquals(300, grande.tamanho().valor().intValueExact());
        assertEquals(256, duzentosECinquentaESeis.valorInteiro().intValueExact());
        assertTrue(larguraAbsurda.largura().orElseThrow().valor().bitLength() > 64);
    }

    @Test
    void listasSaoCopiadasEImutaveis() {
        List<ItemBloco> itens = new ArrayList<>();
        itens.add(Ast.retorna());
        Bloco bloco = new Bloco(Ast.P, itens);

        itens.add(Ast.retorna());

        assertEquals(1, bloco.itens().size());
        assertThrows(UnsupportedOperationException.class, () -> bloco.itens().add(Ast.retorna()));
    }

    @Test
    void rejeitaCampoNulo() {
        assertThrows(NullPointerException.class, () -> new Nome(Ast.P, null));
        assertThrows(NullPointerException.class, () -> new Nome(null, "x"));
        assertThrows(NullPointerException.class, () -> new Bloco(Ast.P, null));
        assertThrows(NullPointerException.class,
                () -> new Chamada(Ast.P, Ast.nome("f"), java.util.Arrays.asList(Ast.num(1), null)));
    }

    @Test
    void larguraSoExisteNosInteiros() {
        assertThrows(IllegalArgumentException.class, () -> Ast.tipo(TipoSimples.Base.REAL, "32"));
        assertThrows(IllegalArgumentException.class, () -> Ast.tipo(TipoSimples.Base.LOGICO, "8"));
        Ast.tipo(TipoSimples.Base.INTEIRO, "16");
        Ast.tipo(TipoSimples.Base.BYTE, "8");
    }

    @Test
    void recursoExigeTipoDeRecurso() {
        assertThrows(IllegalArgumentException.class,
                () -> Ast.recurso(TipoSimples.Base.INTEIRO, "x", Pino.Tipo.DIGITAL, "2"));
        Ast.recurso(TipoSimples.Base.SAIDA_DIGITAL, "led", Pino.Tipo.DIGITAL, "13");
    }

    @Test
    void conversaoExigeTipoNumerico() {
        assertThrows(IllegalArgumentException.class,
                () -> new Conversao(Ast.P, Ast.tipo(TipoSimples.Base.TEXTO), Ast.num(1)));
        new Conversao(Ast.P, Ast.tipo(TipoSimples.Base.REAL), Ast.num(1));
        new Conversao(Ast.P, Ast.tipo(TipoSimples.Base.BYTE, "8"), Ast.real("255.9"));
    }

    @Test
    void complementoTemUmArgumentoEAsDemaisTemDois() {
        Inteiro oito = new Inteiro(Ast.P, "8");

        new OperacaoBits(Ast.P, OperacaoBits.Operador.COMPLEMENTO, oito, Ast.num(15), Optional.empty());
        new OperacaoBits(Ast.P, OperacaoBits.Operador.E_BIT, oito, Ast.num(12), Optional.of(Ast.num(10)));
        assertThrows(IllegalArgumentException.class, () -> new OperacaoBits(Ast.P,
                OperacaoBits.Operador.COMPLEMENTO, oito, Ast.num(15), Optional.of(Ast.num(1))));
        assertThrows(IllegalArgumentException.class, () -> new OperacaoBits(Ast.P,
                OperacaoBits.Operador.DESLOCA_ESQUERDA, oito, Ast.num(1), Optional.empty()));
    }

    @Test
    void leituraDeRecursoExigeONomeEAsOutrasNaoTem() {
        new Leitura(Ast.P, Leitura.Tipo.DIGITAL, Optional.of(Ast.nome("botao")));
        new Leitura(Ast.P, Leitura.Tipo.SERIAL, Optional.empty());
        new Leitura(Ast.P, Leitura.Tipo.RELOGIO, Optional.empty());
        assertThrows(IllegalArgumentException.class,
                () -> new Leitura(Ast.P, Leitura.Tipo.ANALOGICA, Optional.empty()));
        assertThrows(IllegalArgumentException.class,
                () -> new Leitura(Ast.P, Leitura.Tipo.SERIAL, Optional.of(Ast.nome("x"))));
    }

    @Test
    void selecaoExigeAoMenosUmCaso() {
        assertThrows(IllegalArgumentException.class,
                () -> new Selecao(Ast.P, Ast.nome("x"), List.of(), Optional.empty()));
    }

    @Test
    void operadoresSabemSuaCategoria() {
        assertTrue(Binaria.Operador.RESTO.aritmetico());
        assertTrue(Binaria.Operador.MENOR.relacional());
        assertTrue(Binaria.Operador.IGUAL.relacional());
        assertTrue(Binaria.Operador.IGUAL.igualdade());
        assertTrue(Binaria.Operador.OU.logico());
        assertEquals(false, Binaria.Operador.SOMA.relacional());
        assertEquals(false, Binaria.Operador.DIFERENTE.logico());
    }

    @Test
    void tiposSabemSuaFamilia() {
        assertTrue(TipoSimples.Base.BYTE.inteiro());
        assertTrue(TipoSimples.Base.REAL.numerico());
        assertEquals(false, TipoSimples.Base.REAL.inteiro());
        assertTrue(TipoSimples.Base.SAIDA_PWM.recurso());
        assertEquals(false, TipoSimples.Base.VAZIO.recurso());
    }
}
