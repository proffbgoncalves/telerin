package br.edu.iff.telerin.ast;

public sealed interface Comando extends ItemBloco
        permits ComandoSimples, Acao, InicioSerial, Condicional, Selecao, Enquanto,
                Para, Faca, Contado, Interrupcao, Continuacao, Retorno {
}
