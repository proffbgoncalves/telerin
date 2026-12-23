package br.edu.iff.telerin.semantica.tipos;

import static br.edu.iff.telerin.ast.Ast.bin;
import static br.edu.iff.telerin.ast.Ast.em;
import static br.edu.iff.telerin.ast.Ast.logico;
import static br.edu.iff.telerin.ast.Ast.nivel;
import static br.edu.iff.telerin.ast.Ast.num;
import static br.edu.iff.telerin.semantica.tipos.Cenario.bin;
import static br.edu.iff.telerin.semantica.tipos.Cenario.mensagens;
import static br.edu.iff.telerin.semantica.tipos.Cenario.operadorDe;
import static br.edu.iff.telerin.semantica.tipos.Cenario.posicoes;
import static org.junit.jupiter.api.Assertions.assertEquals;

import br.edu.iff.telerin.ast.Binaria.Operador;
import br.edu.iff.telerin.ast.Nome;
import br.edu.iff.telerin.semantica.simbolo.Simbolo;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipo.Vetor;
import br.edu.iff.telerin.semantica.tipos.VerificadorTipos.Sessao;
import java.util.List;
import org.junit.jupiter.api.Test;

// Igualdade, ordem e operadores lógicos (seção 22.3): o que se compara com o quê.
class ComparacoesTest {

    private final Cenario cenario = new Cenario();

    @Test
    void igualdadeAceitaTambemLogicosENiveis() {
        Simbolo l = cenario.variavel("l", Basico.LOGICO);
        Simbolo n = cenario.variavel("n", Basico.NIVEL);
        Nome l1 = cenario.uso(l);
        Nome l2 = cenario.uso(l);
        Nome n1 = cenario.uso(n);
        Nome l3 = cenario.uso(l);
        Nome l4 = cenario.uso(l);
        Nome n2 = cenario.uso(n);
        Nome n3 = cenario.uso(n);
        Sessao sessao = cenario.sessao();

        assertEquals(Basico.LOGICO, sessao.tipoDe(bin(Operador.IGUAL, l1, l2)));
        assertEquals(Basico.LOGICO, sessao.tipoDe(bin(Operador.DIFERENTE, n1, nivel(true))));
        assertEquals(Basico.ERRO, sessao.tipoDe(bin(em(2, 1), Operador.MENOR, l3, l4)));
        assertEquals(Basico.ERRO, sessao.tipoDe(bin(em(3, 1), Operador.MAIOR, n2, n3)));
        assertEquals(List.of("Operador < incompatível com né_lambë e né_lambë",
                "Operador > incompatível com duimë_dammë e duimë_dammë"), mensagens(sessao));
        assertEquals(List.of(operadorDe(em(2, 1)), operadorDe(em(3, 1))), posicoes(sessao));
    }

    @Test
    void naoComparaTextoVetorOpcionalNemTiposDiferentes() {
        Simbolo texto = cenario.constante("t", Basico.TEXTO);
        Simbolo vetor = cenario.variavel("v", new Vetor(TipoInteiro.CANAT, 2));
        Simbolo opcional = cenario.variavel("o", Basico.OPCIONAL);
        Simbolo i = cenario.variavel("i", TipoInteiro.CANAT);
        Simbolo l = cenario.variavel("l", Basico.LOGICO);
        Nome t1 = cenario.uso(texto);
        Nome t2 = cenario.uso(texto);
        Nome v1 = cenario.uso(vetor);
        Nome v2 = cenario.uso(vetor);
        Nome o1 = cenario.uso(opcional);
        Nome o2 = cenario.uso(opcional);
        Nome i1 = cenario.uso(i);
        Nome l1 = cenario.uso(l);
        Sessao sessao = cenario.sessao();

        sessao.tipoDe(bin(em(1, 1), Operador.IGUAL, t1, t2));
        sessao.tipoDe(bin(em(2, 1), Operador.IGUAL, v1, v2));
        sessao.tipoDe(bin(em(3, 1), Operador.DIFERENTE, o1, o2));
        sessao.tipoDe(bin(em(4, 1), Operador.IGUAL, i1, l1));

        assertEquals(List.of("Operador == incompatível com lambë e lambë",
                "Operador == incompatível com [canat; 2] e [canat; 2]",
                "Operador != incompatível com mapa_min e mapa_min",
                "Operador == incompatível com canat e né_lambë"), mensagens(sessao));
        assertEquals(List.of(operadorDe(em(1, 1)), operadorDe(em(2, 1)), operadorDe(em(3, 1)), operadorDe(em(4, 1))),
                posicoes(sessao));
    }

    @Test
    void yeEHecoYeSoDeLogicos() {
        Simbolo a = cenario.variavel("a", Basico.LOGICO);
        Simbolo n = cenario.variavel("n", TipoInteiro.CANAT);
        Nome a1 = cenario.uso(a);
        Nome a2 = cenario.uso(a);
        Nome a3 = cenario.uso(a);
        Nome a4 = cenario.uso(a);
        Nome n1 = cenario.uso(n);
        Nome n2 = cenario.uso(n);
        Sessao sessao = cenario.sessao();

        assertEquals(Basico.LOGICO, sessao.tipoDe(bin(Operador.E, a1, a2)));
        assertEquals(Basico.LOGICO, sessao.tipoDe(bin(Operador.OU, a3, logico(false))));
        assertEquals(Basico.ERRO, sessao.tipoDe(bin(em(2, 1), Operador.E, n1, n2)));
        assertEquals(Basico.ERRO, sessao.tipoDe(bin(em(3, 1), Operador.OU, a4, num(1))));
        assertEquals(List.of("Operador ye incompatível com canat e canat",
                "Operador heco_ye incompatível com né_lambë e canat"), mensagens(sessao));
        assertEquals(List.of(operadorDe(em(2, 1)), operadorDe(em(3, 1))), posicoes(sessao));
    }

    @Test
    void comparacaoDeOrdemEntreTiposDiferentesEErro() {
        Simbolo pequeno = cenario.variavel("p", TipoInteiro.CANAT_MIN);
        Simbolo grande = cenario.variavel("g", TipoInteiro.CANAT);
        Nome p = cenario.uso(pequeno);
        Nome g = cenario.uso(grande);
        Sessao sessao = cenario.sessao();

        sessao.tipoDe(bin(em(1, 1), Operador.MENOR, p, g));

        assertEquals(List.of("Operador < incompatível com canat_min e canat"), mensagens(sessao));
        assertEquals(List.of(operadorDe(em(1, 1))), posicoes(sessao));
    }

    @Test
    void ordemDeLogicosNaoVale() {
        Sessao sessao = cenario.sessao();

        sessao.tipoDe(bin(em(1, 1), Operador.MENOR, logico(true), logico(false)));

        assertEquals(List.of("Operador < incompatível com né_lambë e né_lambë"), mensagens(sessao));
        assertEquals(List.of(operadorDe(em(1, 1))), posicoes(sessao));
    }
}
