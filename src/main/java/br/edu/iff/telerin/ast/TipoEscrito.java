package br.edu.iff.telerin.ast;

// Um tipo como foi escrito no programa, ainda sem significado semântico.
public sealed interface TipoEscrito extends No permits TipoSimples, TipoVetor {
}
