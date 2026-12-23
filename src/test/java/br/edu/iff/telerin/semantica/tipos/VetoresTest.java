package br.edu.iff.telerin.semantica.tipos;

import static br.edu.iff.telerin.ast.Ast.P;
import static br.edu.iff.telerin.ast.Ast.em;
import static br.edu.iff.telerin.ast.Ast.menos;
import static br.edu.iff.telerin.ast.Ast.num;
import static br.edu.iff.telerin.semantica.tipos.Cenario.lista;
import static br.edu.iff.telerin.semantica.tipos.Cenario.mensagens;
import static br.edu.iff.telerin.semantica.tipos.Cenario.posicoes;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.ast.AcessoVetor;
import br.edu.iff.telerin.ast.Binaria.Operador;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.ast.ListaVetor;
import br.edu.iff.telerin.ast.Literal;
import br.edu.iff.telerin.ast.Nome;
import br.edu.iff.telerin.semantica.constantes.ValorConstante;
import br.edu.iff.telerin.semantica.simbolo.Simbolo;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import br.edu.iff.telerin.semantica.tipo.Vetor;
import br.edu.iff.telerin.semantica.tipos.VerificadorTipos.Sessao;
import java.math.BigInteger;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

// Acesso vetor[i] e lista vetorial [a, b, c] (seções 20 e 22.6).
class VetoresTest {

    private static final TipoInteiro CANAT = TipoInteiro.CANAT;
    private static final TipoInteiro CANAT_MIN = TipoInteiro.CANAT_MIN;
    private static final Vetor TRES_BYTES = new Vetor(CANAT_MIN, 3);

    private final Cenario cenario = new Cenario();

    private AcessoVetor acesso(Simbolo vetor, Expressao indice) {
        return new AcessoVetor(P, this.cenario.uso(vetor), indice);
    }

    private static ValorConstante.Inteiro byteDe(long valor) {
        return new ValorConstante.Inteiro(BigInteger.valueOf(valor), CANAT_MIN);
    }

    // ---- acesso ----

    @Test
    void acessoDaOElementoEIndiceConstanteDentroDosLimitesNaoPedeVerificacao() {
        Simbolo v = this.cenario.variavel("v", TRES_BYTES);
        AcessoVetor primeiro = this.acesso(v, num(0));
        AcessoVetor ultimo = this.acesso(v, num(2));
        Sessao sessao = this.cenario.sessao();

        assertEquals(CANAT_MIN, sessao.tipoDe(primeiro));
        assertEquals(CANAT_MIN, sessao.tipoDe(ultimo));

        assertTrue(sessao.resultado().semErros());
        assertTrue(sessao.resultado().limitesDinamicos().isEmpty());
        assertFalse(sessao.resultado().exigeVerificacaoDeLimites(ultimo));
    }

    @Test
    void indiceConstanteForaDoIntervaloEErroNoIndice() {
        Simbolo v = this.cenario.variavel("v", TRES_BYTES);
        AcessoVetor acima = this.acesso(v, num(em(4, 9), "3"));
        AcessoVetor negativo = this.acesso(v, menos(num(1)));
        Sessao sessao = this.cenario.sessao();

        assertEquals(Basico.ERRO, sessao.tipoDe(acima));
        sessao.tipoDe(negativo);

        assertEquals(List.of("Índice -1 fora do intervalo 0 a 2", "Índice 3 fora do intervalo 0 a 2"),
                mensagens(sessao));
        assertEquals(em(4, 9), sessao.resultado().problemas().get(1).posicao());
    }

    @Test
    void indiceNaoConstanteVaiParaLimitesDinamicos() {
        Simbolo v = this.cenario.variavel("v", TRES_BYTES);
        Simbolo i = this.cenario.variavel("i", CANAT_MIN);
        AcessoVetor variavel = this.acesso(v, this.cenario.uso(i));
        AcessoVetor expressao = this.acesso(v, Cenario.bin(P, Operador.SOMA,
                this.cenario.uso(i), num(1)));
        AcessoVetor fixo = this.acesso(v, num(1));
        Sessao sessao = this.cenario.sessao();

        sessao.tipoDe(variavel);
        sessao.tipoDe(expressao);
        sessao.tipoDe(fixo);

        assertTrue(sessao.resultado().semErros());
        assertEquals(2, sessao.resultado().limitesDinamicos().size());
        assertTrue(sessao.resultado().exigeVerificacaoDeLimites(variavel));
        assertTrue(sessao.resultado().exigeVerificacaoDeLimites(expressao));
        assertFalse(sessao.resultado().exigeVerificacaoDeLimites(fixo));
    }

    @Test
    void indiceDeQualquerTipoInteiroEAceito() {
        Simbolo v = this.cenario.variavel("v", TRES_BYTES);
        Simbolo pequeno = this.cenario.variavel("p", new TipoInteiro(true, 8));
        Simbolo grande = this.cenario.variavel("g", new TipoInteiro(false, 32));
        AcessoVetor a = this.acesso(v, this.cenario.uso(pequeno));
        AcessoVetor b = this.acesso(v, this.cenario.uso(grande));
        Sessao sessao = this.cenario.sessao();

        assertEquals(CANAT_MIN, sessao.tipoDe(a));
        assertEquals(CANAT_MIN, sessao.tipoDe(b));
        assertTrue(sessao.resultado().semErros());
    }

    @Test
    void indiceNaoInteiroEErro() {
        Simbolo v = this.cenario.variavel("v", TRES_BYTES);
        AcessoVetor real = this.acesso(v, Cenario.real(em(2, 5), "1.0"));
        AcessoVetor logico = this.acesso(v, new Literal(em(3, 5), Literal.Categoria.VERDADEIRO, "né"));
        Sessao sessao = this.cenario.sessao();

        sessao.tipoDe(real);
        sessao.tipoDe(logico);

        assertEquals(List.of("Índice de vetor deve ser inteiro: duinë",
                "Índice de vetor deve ser inteiro: né_lambë"), mensagens(sessao));
        assertEquals(List.of(em(2, 5), em(3, 5)), posicoes(sessao));
    }

    @Test
    void indexarAlgoQueNaoEVetorEErroNoNome() {
        Simbolo x = this.cenario.variavel("x", CANAT);
        Nome uso = this.cenario.uso(em(3, 5), x);
        AcessoVetor acesso = new AcessoVetor(P, uso, num(0));
        Sessao sessao = this.cenario.sessao();

        TipoSemantico tipo = sessao.tipoDe(acesso);

        assertEquals(Basico.ERRO, tipo);
        assertEquals(List.of("Valor não é vetor: x"), mensagens(sessao));
        assertEquals(em(3, 5), sessao.resultado().problemas().get(0).posicao());
        assertTrue(sessao.resultado().limitesDinamicos().isEmpty());
    }

    @Test
    void indiceComErroNaoGeraMensagemSobreOAcesso() {
        Simbolo v = this.cenario.variavel("v", TRES_BYTES);
        AcessoVetor acesso = this.acesso(v, num(em(2, 3), "99999999999"));
        Sessao sessao = this.cenario.sessao();

        assertEquals(Basico.ERRO, sessao.tipoDe(acesso));
        assertEquals(List.of("Valor fora da faixa de canat: 99999999999"), mensagens(sessao));
    }

    @Test
    void indexarVetorDeVetoresDaOVetorInterno() {
        Vetor matriz = new Vetor(new Vetor(CANAT, 2), 2);
        Simbolo m = this.cenario.variavel("m", matriz);
        AcessoVetor linha = this.acesso(m, num(1));
        Sessao sessao = this.cenario.sessao();

        assertEquals(new Vetor(CANAT, 2), sessao.tipoDe(linha));
    }

    @Test
    void acessoNuncaEConstanteMesmoSobConstanteNomeada() {
        // a seção 22.2 não inclui a indexação entre as expressões constantes
        Simbolo v = this.cenario.constante("v", TRES_BYTES);
        AcessoVetor acesso = this.acesso(v, num(0));
        Sessao sessao = this.cenario.sessao();

        sessao.tipoDe(acesso);

        assertTrue(sessao.valorConstante(acesso).isEmpty());
        assertTrue(sessao.resultado().semErros());
    }

    // ---- lista vetorial ----

    @Test
    void listaAdotaOTipoDoContextoEOElementoAdotaOTipoDoElemento() {
        ListaVetor lista = lista(num(1), num(2), num(3));
        Sessao sessao = this.cenario.sessao();

        TipoSemantico tipo = sessao.exigir(lista, TRES_BYTES);

        assertEquals(TRES_BYTES, tipo);
        assertEquals(CANAT_MIN, sessao.resultado().tipoDe(lista.elementos().get(1)).orElseThrow());
        assertEquals(Optional.of(new ValorConstante.Vetor(List.of(byteDe(1), byteDe(2), byteDe(3)))),
                sessao.valorConstante(lista));
        assertTrue(sessao.resultado().semErros());
    }

    @Test
    void elementoQueNaoCabeNoTipoDoElementoEErroNoElemento() {
        ListaVetor lista = lista(num(1), num(em(2, 14), "256"), num(3));
        Sessao sessao = this.cenario.sessao();

        TipoSemantico tipo = sessao.exigir(lista, TRES_BYTES);

        assertEquals(Basico.ERRO, tipo);
        assertEquals(List.of("Valor fora da faixa de canat_min: 256"), mensagens(sessao));
        assertEquals(em(2, 14), sessao.resultado().problemas().get(0).posicao());
        assertTrue(sessao.valorConstante(lista).isEmpty());
    }

    @Test
    void listaComTipoDeElementoErradoDaUmaMensagemPorElemento() {
        ListaVetor lista = lista(Cenario.real(em(1, 2), "1.0"), num(2),
                new Literal(em(1, 9), Literal.Categoria.VERDADEIRO, "né"));
        Sessao sessao = this.cenario.sessao();

        sessao.exigir(lista, TRES_BYTES);

        assertEquals(List.of("Tipos incompatíveis: esperado canat_min recebido duinë",
                "Tipos incompatíveis: esperado canat_min recebido né_lambë"), mensagens(sessao));
    }

    @Test
    void listaVaziaEErroMesmoComContexto() {
        // e19: [canat_min; 1] v = [];
        ListaVetor vazia = lista(em(8, 24));
        Sessao sessao = this.cenario.sessao();

        TipoSemantico tipo = sessao.exigir(vazia, new Vetor(CANAT_MIN, 1));

        assertEquals(Basico.ERRO, tipo);
        assertEquals(List.of("Lista vetorial vazia"), mensagens(sessao));
        assertEquals(em(8, 24), sessao.resultado().problemas().get(0).posicao());
    }

    @Test
    void comprimentoDiferenteDoDoDestinoEErroNaLista() {
        // e10: [canat_min; 3] valores = [1, 2];
        ListaVetor curta = lista(em(8, 30), num(1), num(2));
        ListaVetor longa = lista(em(9, 33), num(1), num(2), num(3), num(4));
        Sessao sessao = this.cenario.sessao();

        sessao.exigir(curta, TRES_BYTES);
        sessao.exigir(longa, TRES_BYTES);

        assertEquals(List.of("Lista vetorial espera 3 elemento(s), recebeu 2",
                "Lista vetorial espera 3 elemento(s), recebeu 4"), mensagens(sessao));
        assertEquals(em(8, 30), sessao.resultado().problemas().get(0).posicao());
    }

    @Test
    void listaSemContextoNaoTemTipo() {
        ListaVetor lista = lista(em(4, 6), num(em(1, 2), "1"), num(em(1, 5), "2"));
        Sessao sessao = this.cenario.sessao();

        TipoSemantico tipo = sessao.tipoDe(lista);

        assertEquals(Basico.ERRO, tipo);
        assertEquals(List.of("Lista vetorial sem tipo esperado"), mensagens(sessao));
        assertEquals(List.of(em(4, 6)), posicoes(sessao));
    }

    @Test
    void listaEmContextoQueNaoEVetorialEIncompativel() {
        ListaVetor lista = lista(em(5, 7), num(1), num(2));
        Sessao sessao = this.cenario.sessao();

        sessao.tipoDe(lista, Contexto.de(CANAT));

        assertEquals(List.of("Tipos incompatíveis: esperado canat recebido lista vetorial"), mensagens(sessao));
        assertEquals(List.of(em(5, 7)), posicoes(sessao));
    }

    @Test
    void listaDeListasUsaOTipoDoElementoComoContextoDoInterior() {
        Vetor matriz = new Vetor(new Vetor(CANAT_MIN, 2), 2);
        ListaVetor interna1 = lista(num(1), num(2));
        ListaVetor interna2 = lista(num(3), num(4));
        ListaVetor externa = lista(interna1, interna2);
        Sessao sessao = this.cenario.sessao();

        TipoSemantico tipo = sessao.exigir(externa, matriz);

        assertEquals(matriz, tipo);
        assertEquals(new Vetor(CANAT_MIN, 2), sessao.resultado().tipoDe(interna2).orElseThrow());
        assertTrue(sessao.resultado().semErros());
    }

    @Test
    void elementosSaoTipadosMesmoQuandoOComprimentoEstaErrado() {
        // os erros dos elementos aparecem junto com o do comprimento
        ListaVetor lista = lista(em(1, 1), num(em(1, 2), "300"), num(1));
        Sessao sessao = this.cenario.sessao();

        sessao.exigir(lista, TRES_BYTES);

        assertEquals(List.of("Lista vetorial espera 3 elemento(s), recebeu 2",
                "Valor fora da faixa de canat_min: 300"), mensagens(sessao));
    }

    @Test
    void elementoNaoConstanteTornaAListaNaoConstante() {
        Simbolo x = this.cenario.variavel("x", CANAT_MIN);
        ListaVetor lista = lista(num(1), this.cenario.uso(x), num(3));
        Sessao sessao = this.cenario.sessao();

        TipoSemantico tipo = sessao.exigir(lista, TRES_BYTES);

        assertEquals(TRES_BYTES, tipo);
        assertTrue(sessao.valorConstante(lista).isEmpty());
        assertTrue(sessao.resultado().semErros());
    }
}
