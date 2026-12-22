package br.edu.iff.telerin.ast;

import java.util.List;
import java.util.Optional;

// Atalhos para montar AST à mão nos testes (a análise semântica é testada sem passar pelo parser).
// Sem posição explícita, o nó nasce em 1:1; nos testes de diagnóstico, passe a posição do que importa.
public final class Ast {

    public static final Posicao P = new Posicao(1, 1);

    private Ast() {
    }

    public static Posicao em(int linha, int coluna) {
        return new Posicao(linha, coluna);
    }

    // ---- tipos ----

    public static TipoSimples tipo(TipoSimples.Base base) {
        return new TipoSimples(P, base);
    }

    public static TipoSimples tipo(Posicao posicao, TipoSimples.Base base) {
        return new TipoSimples(posicao, base);
    }

    // canat<largura>, canat_min<largura>: a largura entra como lexema, inclusive se for inválida.
    public static TipoSimples tipo(TipoSimples.Base base, String largura) {
        return new TipoSimples(P, base, Optional.of(new Inteiro(P, largura)));
    }

    public static TipoVetor vetor(TipoSimples.Base elemento, String tamanho) {
        return new TipoVetor(P, tipo(elemento), new Inteiro(P, tamanho));
    }

    // ---- expressões ----

    public static Literal num(long valor) {
        return new Literal(P, Literal.Categoria.INTEIRO, Long.toString(valor));
    }

    public static Literal num(Posicao posicao, String lexema) {
        return new Literal(posicao, Literal.Categoria.INTEIRO, lexema);
    }

    public static Literal real(String lexema) {
        return new Literal(P, Literal.Categoria.REAL, lexema);
    }

    public static Literal texto(String lexemaComAspas) {
        return new Literal(P, Literal.Categoria.TEXTO, lexemaComAspas);
    }

    public static Literal logico(boolean valor) {
        return new Literal(P, valor ? Literal.Categoria.VERDADEIRO : Literal.Categoria.FALSO,
                valor ? "né" : "aba_né");
    }

    public static Literal nivel(boolean alto) {
        return new Literal(P, alto ? Literal.Categoria.ALTO : Literal.Categoria.BAIXO,
                alto ? "duimë" : "dammë");
    }

    public static Nome nome(String texto) {
        return new Nome(P, texto);
    }

    public static Nome nome(Posicao posicao, String texto) {
        return new Nome(posicao, texto);
    }

    public static Binaria bin(Binaria.Operador operador, Expressao esquerda, Expressao direita) {
        return new Binaria(P, operador, P, esquerda, direita);
    }

    public static Binaria soma(Expressao esquerda, Expressao direita) {
        return bin(Binaria.Operador.SOMA, esquerda, direita);
    }

    public static Unaria menos(Expressao operando) {
        return new Unaria(P, Unaria.Operador.MENOS, operando);
    }

    public static Chamada chama(String funcao, Expressao... argumentos) {
        return new Chamada(P, nome(funcao), List.of(argumentos));
    }

    public static AcessoVetor indice(String vetor, Expressao indice) {
        return new AcessoVetor(P, nome(vetor), indice);
    }

    // ---- declarações ----

    public static Identificador id(String texto) {
        return new Identificador(P, texto);
    }

    public static Identificador id(Posicao posicao, String texto) {
        return new Identificador(posicao, texto);
    }

    public static Variavel var(TipoEscrito tipo, String nome, Expressao inicializador) {
        return new Variavel(P, tipo, id(nome), Optional.of(inicializador));
    }

    public static Variavel varSemValor(TipoEscrito tipo, String nome) {
        return new Variavel(P, tipo, id(nome), Optional.empty());
    }

    public static Constante constante(TipoEscrito tipo, String nome, Expressao valor) {
        return new Constante(P, tipo, id(nome), valor);
    }

    public static Parametro param(TipoEscrito tipo, String nome) {
        return new Parametro(P, tipo, id(nome));
    }

    public static Recurso recurso(TipoSimples.Base base, String nome, Pino.Tipo tipoPino, String pino) {
        return new Recurso(P, tipo(base), id(nome),
                new Pino(P, tipoPino, new Inteiro(P, pino)), Optional.empty());
    }

    public static Recurso recurso(TipoSimples.Base base, String nome, Pino.Tipo tipoPino, String pino,
                                  Expressao valorInicial) {
        return new Recurso(P, tipo(base), id(nome),
                new Pino(P, tipoPino, new Inteiro(P, pino)), Optional.of(valorInicial));
    }

    // ---- comandos e blocos ----

    public static Bloco bloco(ItemBloco... itens) {
        return new Bloco(P, List.of(itens));
    }

    public static Atribuicao atribui(Alvo alvo, Expressao valor) {
        return new Atribuicao(P, alvo, valor);
    }

    public static Retorno retorna(Expressao valor) {
        return new Retorno(P, Optional.of(valor));
    }

    public static Retorno retorna() {
        return new Retorno(P, Optional.empty());
    }

    public static Impressao imprime(Expressao valor) {
        return new Impressao(P, Impressao.Modo.IMPRIME_LINHA, valor);
    }

    public static ComandoChamada ela(Chamada chamada) {
        return new ComandoChamada(P, chamada);
    }

    public static Funcao funcao(TipoEscrito retorno, String nome, List<Parametro> parametros, Bloco corpo) {
        return new Funcao(P, retorno, id(nome), parametros, corpo);
    }

    public static Programa programa(List<Recurso> recursos, List<Declaracao> globais,
                                    List<Funcao> funcoes, Bloco minya, Bloco vola) {
        return new Programa(P, recursos, globais, funcoes, minya, vola);
    }

    // hauda cava {} minya cava {} vola cava {}
    public static Programa programaVazio() {
        return programa(List.of(), List.of(), List.of(), bloco(), bloco());
    }
}
