package br.edu.iff.telerin.ast;

public sealed interface Expressao extends No
        permits Alvo, Literal, Unaria, Binaria, Chamada, Conversao, OperacaoBits,
                Duracao, Leitura, ListaVetor {
}
