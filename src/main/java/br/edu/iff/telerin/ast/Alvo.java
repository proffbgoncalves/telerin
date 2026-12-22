package br.edu.iff.telerin.ast;

// O que pode ficar à esquerda de uma atribuição: nome ou elemento de vetor.
public sealed interface Alvo extends Expressao permits Nome, AcessoVetor {
}
