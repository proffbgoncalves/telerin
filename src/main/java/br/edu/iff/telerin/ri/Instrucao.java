package br.edu.iff.telerin.ri;

import static java.util.Objects.requireNonNull;

import java.util.List;
import java.util.Optional;

// Os passos do programa, executados na ordem da lista. O controle de fluxo continua estruturado
// (Decisao, Laco, Escopo): os únicos saltos são para um laço que contém a instrução, pelo número dele.
public sealed interface Instrucao {

    // Cria 'destino' com o resultado de uma operação.
    record Calcula(Variavel destino, Operacao operacao) implements Instrucao {

        public Calcula {
            requireNonNull(destino, "destino");
            requireNonNull(operacao, "operacao");
        }
    }

    // Cria 'variavel' com um valor pronto.
    record Declara(Variavel variavel, Valor valor) implements Instrucao {

        public Declara {
            requireNonNull(variavel, "variavel");
            requireNonNull(valor, "valor");
        }
    }

    record Atribui(Variavel destino, Valor valor) implements Instrucao {

        public Atribui {
            requireNonNull(destino, "destino");
            requireNonNull(valor, "valor");
        }
    }

    // O índice já foi conferido.
    record AtribuiElemento(Variavel vetor, Valor indice, Valor valor) implements Instrucao {

        public AtribuiElemento {
            requireNonNull(vetor, "vetor");
            requireNonNull(indice, "indice");
            requireNonNull(valor, "valor");
        }
    }

    // Chamada como comando: o resultado, se houver, é descartado.
    record Executa(Operacao.Chamada chamada) implements Instrucao {

        public Executa {
            requireNonNull(chamada, "chamada");
        }
    }

    record Decisao(Valor condicao, List<Instrucao> entao, List<Instrucao> senao) implements Instrucao {

        public Decisao {
            requireNonNull(condicao, "condicao");
            entao = List.copyOf(entao);
            senao = List.copyOf(senao);
        }
    }

    // Bloco que limita a vida do que declara (a variável do vola_delia).
    record Escopo(List<Instrucao> corpo) implements Instrucao {

        public Escopo {
            corpo = List.copyOf(corpo);
        }
    }

    // Repete antes, corpo, depois até um SaiSeNao, um Interrompe ou um Retorna. O teste do vola_né e do
    // vola_delia fica em 'antes'; a atualização do vola_delia e o teste do vola_car, em 'depois'.
    // Continua(numero) salta para o começo de 'depois'.
    record Laco(int numero, List<Instrucao> antes, List<Instrucao> corpo, List<Instrucao> depois)
            implements Instrucao {

        public Laco {
            antes = List.copyOf(antes);
            corpo = List.copyOf(corpo);
            depois = List.copyOf(depois);
        }
    }

    // O teste de um laço: aparece só no nível de cima de 'antes' ou de 'depois' dele.
    record SaiSeNao(Valor condicao, int laco) implements Instrucao {

        public SaiSeNao {
            requireNonNull(condicao, "condicao");
        }
    }

    // lanca
    record Interrompe(int laco) implements Instrucao {
    }

    // vola_minya
    record Continua(int laco) implements Instrucao {
    }

    record Retorna(Optional<Valor> valor) implements Instrucao {

        public Retorna {
            requireNonNull(valor, "valor");
        }
    }

    record IniciaSerial(int taxa) implements Instrucao {
    }

    record Imprime(Valor valor, boolean quebraLinha) implements Instrucao {

        public Imprime {
            requireNonNull(valor, "valor");
        }
    }

    record EscreveByte(Valor valor) implements Instrucao {

        public EscreveByte {
            requireNonNull(valor, "valor");
        }
    }

    record EscreveDigital(Variavel recurso, Valor valor) implements Instrucao {

        public EscreveDigital {
            requireNonNull(recurso, "recurso");
            requireNonNull(valor, "valor");
        }
    }

    record EscrevePwm(Variavel recurso, Valor valor) implements Instrucao {

        public EscrevePwm {
            requireNonNull(recurso, "recurso");
            requireNonNull(valor, "valor");
        }
    }

    record Espera(Valor duracao) implements Instrucao {

        public Espera {
            requireNonNull(duracao, "duracao");
        }
    }
}
