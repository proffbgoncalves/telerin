package br.edu.iff.telerin.ast;

// Comandos que começam com 'ela'.
public sealed interface Acao extends Comando
        permits Impressao, Espera, EscritaRecurso, ComandoChamada {
}
