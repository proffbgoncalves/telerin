package br.edu.iff.telerin.ast;

// Todo nó da AST informa onde começa: o primeiro token que ele cobre.
// A AST guarda o que foi escrito, mesmo que seja inválido (largura 7, vetor de tamanho 0);
// quem rejeita é a análise semântica, não a construção da árvore.
// Os records comparam por conteúdo: dois nós iguais podem ser pontos diferentes do programa.
// Para guardar informação por nó, use IdentityHashMap, nunca HashMap, HashSet ou equals.
public interface No {

    Posicao posicao();
}
