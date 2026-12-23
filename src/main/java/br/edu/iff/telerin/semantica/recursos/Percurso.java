package br.edu.iff.telerin.semantica.recursos;

import br.edu.iff.telerin.ast.AcessoVetor;
import br.edu.iff.telerin.ast.Atribuicao;
import br.edu.iff.telerin.ast.Binaria;
import br.edu.iff.telerin.ast.Bloco;
import br.edu.iff.telerin.ast.Caso;
import br.edu.iff.telerin.ast.Chamada;
import br.edu.iff.telerin.ast.ComandoChamada;
import br.edu.iff.telerin.ast.ComandoSimples;
import br.edu.iff.telerin.ast.Condicional;
import br.edu.iff.telerin.ast.Constante;
import br.edu.iff.telerin.ast.Contado;
import br.edu.iff.telerin.ast.Continuacao;
import br.edu.iff.telerin.ast.Conversao;
import br.edu.iff.telerin.ast.Duracao;
import br.edu.iff.telerin.ast.Enquanto;
import br.edu.iff.telerin.ast.EscritaRecurso;
import br.edu.iff.telerin.ast.Espera;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.ast.Faca;
import br.edu.iff.telerin.ast.Funcao;
import br.edu.iff.telerin.ast.Impressao;
import br.edu.iff.telerin.ast.InicioPara;
import br.edu.iff.telerin.ast.InicioSerial;
import br.edu.iff.telerin.ast.Interrupcao;
import br.edu.iff.telerin.ast.ItemBloco;
import br.edu.iff.telerin.ast.Leitura;
import br.edu.iff.telerin.ast.ListaVetor;
import br.edu.iff.telerin.ast.Literal;
import br.edu.iff.telerin.ast.No;
import br.edu.iff.telerin.ast.Nome;
import br.edu.iff.telerin.ast.OperacaoBits;
import br.edu.iff.telerin.ast.Para;
import br.edu.iff.telerin.ast.Programa;
import br.edu.iff.telerin.ast.Retorno;
import br.edu.iff.telerin.ast.Selecao;
import br.edu.iff.telerin.ast.Unaria;
import br.edu.iff.telerin.ast.Variavel;
import java.util.ArrayList;
import java.util.List;

// Percurso em pré-ordem: devolve cada item de bloco e cada expressão uma vez, o pai antes dos
// filhos, na ordem do texto. Os switches são exaustivos sobre as interfaces seladas, sem default:
// um nó novo na AST quebra a compilação aqui em vez de passar em silêncio sem ser visitado.
// Os nomes de uso (destino de atribuição, recurso, função chamada, vetor) também são devolvidos.
public final class Percurso {

    private Percurso() {
    }

    // Os corpos de todas as funções, depois minya e vola.
    public static List<Bloco> corpos(Programa programa) {
        List<Bloco> corpos = new ArrayList<>(programa.funcoes().stream().map(Funcao::corpo).toList());
        corpos.add(programa.minya());
        corpos.add(programa.vola());
        return corpos;
    }

    public static List<No> nos(Bloco bloco) {
        List<No> nos = new ArrayList<>();
        visitarBloco(bloco, nos);
        return nos;
    }

    public static List<No> nos(ItemBloco item) {
        List<No> nos = new ArrayList<>();
        visitarItem(item, nos);
        return nos;
    }

    public static List<No> nos(Expressao expressao) {
        List<No> nos = new ArrayList<>();
        visitarExpressao(expressao, nos);
        return nos;
    }

    private static void visitarBloco(Bloco bloco, List<No> nos) {
        bloco.itens().forEach(item -> visitarItem(item, nos));
    }

    private static void visitarItem(ItemBloco item, List<No> nos) {
        nos.add(item);
        switch (item) {
            case Variavel variavel -> variavel.inicializador().ifPresent(e -> visitarExpressao(e, nos));
            case Constante constante -> visitarExpressao(constante.valor(), nos);
            case Atribuicao atribuicao -> {
                visitarExpressao(atribuicao.alvo(), nos);
                visitarExpressao(atribuicao.valor(), nos);
            }
            case ComandoChamada comando -> visitarExpressao(comando.chamada(), nos);
            case Impressao impressao -> visitarExpressao(impressao.valor(), nos);
            case Espera espera -> visitarExpressao(espera.duracao(), nos);
            case EscritaRecurso escrita -> {
                visitarExpressao(escrita.valor(), nos);
                visitarExpressao(escrita.recurso(), nos);
            }
            case InicioSerial inicio -> { }
            case Interrupcao interrupcao -> { }
            case Continuacao continuacao -> { }
            case Retorno retorno -> retorno.valor().ifPresent(e -> visitarExpressao(e, nos));
            case Condicional condicional -> visitarCondicional(condicional, nos);
            case Selecao selecao -> visitarSelecao(selecao, nos);
            case Enquanto enquanto -> {
                visitarExpressao(enquanto.condicao(), nos);
                visitarBloco(enquanto.corpo(), nos);
            }
            case Para para -> visitarPara(para, nos);
            case Faca faca -> {
                visitarBloco(faca.corpo(), nos);
                visitarExpressao(faca.condicao(), nos);
            }
            case Contado contado -> {
                visitarExpressao(contado.contagem(), nos);
                visitarBloco(contado.corpo(), nos);
            }
        }
    }

    private static void visitarCondicional(Condicional condicional, List<No> nos) {
        visitarExpressao(condicional.condicao(), nos);
        visitarBloco(condicional.entao(), nos);
        condicional.senao().ifPresent(bloco -> visitarBloco(bloco, nos));
    }

    private static void visitarSelecao(Selecao selecao, List<No> nos) {
        visitarExpressao(selecao.seletor(), nos);
        for (Caso caso : selecao.casos()) {
            visitarExpressao(caso.valor(), nos);
            visitarBloco(caso.corpo(), nos);
        }
        selecao.padrao().ifPresent(bloco -> visitarBloco(bloco, nos));
    }

    private static void visitarPara(Para para, List<No> nos) {
        para.inicio().ifPresent(inicio -> visitarInicioPara(inicio, nos));
        para.condicao().ifPresent(condicao -> visitarExpressao(condicao, nos));
        para.atualizacao().ifPresent(atualizacao -> visitarItem(atualizacao, nos));
        visitarBloco(para.corpo(), nos);
    }

    private static void visitarInicioPara(InicioPara inicio, List<No> nos) {
        switch (inicio) {
            case Variavel variavel -> visitarItem(variavel, nos);
            case ComandoSimples comando -> visitarItem(comando, nos);
        }
    }

    private static void visitarExpressao(Expressao expressao, List<No> nos) {
        nos.add(expressao);
        switch (expressao) {
            case Nome nome -> { }
            case Literal literal -> { }
            case Duracao duracao -> { }
            case AcessoVetor acesso -> {
                visitarExpressao(acesso.vetor(), nos);
                visitarExpressao(acesso.indice(), nos);
            }
            case Unaria unaria -> visitarExpressao(unaria.operando(), nos);
            case Binaria binaria -> {
                visitarExpressao(binaria.esquerda(), nos);
                visitarExpressao(binaria.direita(), nos);
            }
            case Chamada chamada -> {
                visitarExpressao(chamada.funcao(), nos);
                chamada.argumentos().forEach(argumento -> visitarExpressao(argumento, nos));
            }
            case Conversao conversao -> visitarExpressao(conversao.operando(), nos);
            case OperacaoBits bits -> {
                visitarExpressao(bits.primeiro(), nos);
                bits.segundo().ifPresent(segundo -> visitarExpressao(segundo, nos));
            }
            case Leitura leitura -> leitura.recurso().ifPresent(recurso -> visitarExpressao(recurso, nos));
            case ListaVetor lista -> lista.elementos().forEach(elemento -> visitarExpressao(elemento, nos));
        }
    }
}
