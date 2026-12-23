package br.edu.iff.telerin.ast;

// Origem de um nó no arquivo: linha e coluna, ambas contadas a partir de 1.
// O ANTLR conta a coluna a partir de 0; quem constrói a AST soma 1 (como o ColetorErros).
public record Posicao(int linha, int coluna) {

    public Posicao {
        if (linha < 1 || coluna < 1) {
            throw new IllegalArgumentException("Posição começa em 1: " + linha + ":" + coluna);
        }
    }

    @Override
    public String toString() {
        return linha + ":" + coluna;
    }
}
