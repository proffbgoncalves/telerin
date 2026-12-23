package br.edu.iff.telerin.ast;

// Variável ou constante, global ou local.
public sealed interface Declaracao extends ItemBloco permits Variavel, Constante {

    TipoEscrito tipo();

    Identificador nome();
}
