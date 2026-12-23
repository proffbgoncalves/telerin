package br.edu.iff.telerin.ri;

import br.edu.iff.telerin.semantica.tipo.TipoSemantico;

// O que uma instrução pode ler: algo já calculado, que se lê sem efeito e sem falhar.
public sealed interface Valor permits Imediato, Variavel {

    TipoSemantico tipo();
}
