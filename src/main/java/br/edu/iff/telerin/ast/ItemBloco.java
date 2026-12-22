package br.edu.iff.telerin.ast;

// O que cabe dentro de um bloco: declaração local ou comando.
public sealed interface ItemBloco extends No permits Declaracao, Comando {
}
