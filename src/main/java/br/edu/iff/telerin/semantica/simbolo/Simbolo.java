package br.edu.iff.telerin.semantica.simbolo;

import static java.util.Objects.requireNonNull;

import br.edu.iff.telerin.ast.No;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import java.util.List;

// Um nome declarado. 'tipo' é o tipo do valor (o retorno, no caso de função; VAZIO em
// procedimento). 'parametros' só existe em função e procedimento. 'declaracao' é o nó da AST
// que o declarou. Dois símbolos são o mesmo apenas se forem o mesmo objeto: nós de AST montados
// à mão em teste podem ser iguais por conteúdo sem serem a mesma declaração.
public record Simbolo(String nome, Categoria categoria, TipoSemantico tipo,
                      List<Simbolo> parametros, No declaracao) {

    public enum Categoria {
        VARIAVEL,
        CONSTANTE,
        PARAMETRO,
        PARAMETRO_RECURSO,
        FUNCAO,
        PROCEDIMENTO,
        RECURSO
    }

    public Simbolo {
        requireNonNull(nome, "nome");
        requireNonNull(categoria, "categoria");
        requireNonNull(tipo, "tipo");
        parametros = List.copyOf(parametros);
        requireNonNull(declaracao, "declaracao");
        if (!parametros.isEmpty() && !chamavel(categoria)) {
            throw new IllegalArgumentException("Só função e procedimento têm parâmetros: " + nome);
        }
    }

    public Simbolo(String nome, Categoria categoria, TipoSemantico tipo, No declaracao) {
        this(nome, categoria, tipo, List.of(), declaracao);
    }

    // Pode ficar à esquerda de uma atribuição. Parâmetro de dados é cópia local mutável.
    public boolean gravavel() {
        return categoria == Categoria.VARIAVEL || categoria == Categoria.PARAMETRO;
    }

    public boolean chamavel() {
        return chamavel(categoria);
    }

    // Pode aparecer como valor numa expressão. Função, procedimento e recurso não são valores.
    public boolean valor() {
        return categoria == Categoria.VARIAVEL
                || categoria == Categoria.CONSTANTE
                || categoria == Categoria.PARAMETRO;
    }

    // Recurso declarado em hauda ou parâmetro de capacidade.
    public boolean recurso() {
        return categoria == Categoria.RECURSO || categoria == Categoria.PARAMETRO_RECURSO;
    }

    private static boolean chamavel(Categoria categoria) {
        return categoria == Categoria.FUNCAO || categoria == Categoria.PROCEDIMENTO;
    }

    @Override
    public boolean equals(Object outro) {
        return this == outro;
    }

    @Override
    public int hashCode() {
        return System.identityHashCode(this);
    }

    @Override
    public String toString() {
        return categoria + " " + nome + ": " + tipo;
    }
}
