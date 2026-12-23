package br.edu.iff.telerin.semantica.tipo;

// O tipo que a análise semântica atribui a cada expressão e símbolo, já com significado
// (larguras válidas, capacidade do recurso). Diferente do TipoEscrito da AST, que guarda o texto.
public sealed interface TipoSemantico permits Basico, TipoInteiro, Vetor, TipoRecurso {

    // Tipo que marca uma expressão já reportada como errada: quem o recebe não reporta de novo.
    default boolean erro() {
        return this == Basico.ERRO;
    }
}
