package br.edu.iff.telerin.ast;

// Os comandos que o 'para' aceita na atualização: atribuição ou chamada com 'ela'.
public sealed interface ComandoSimples extends Comando, InicioPara
        permits Atribuicao, ComandoChamada {
}
