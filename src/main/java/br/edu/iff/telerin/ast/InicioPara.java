package br.edu.iff.telerin.ast;

// O que pode abrir um 'para': declaração com inicializador, atribuição ou chamada com 'ela'.
public sealed interface InicioPara extends No permits Variavel, ComandoSimples {
}
