package br.edu.iff.telerin.ri;

import static java.util.Objects.requireNonNull;

import br.edu.iff.telerin.ast.Binaria;
import br.edu.iff.telerin.ast.OperacaoBits;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import br.edu.iff.telerin.semantica.tipo.Vetor;
import java.util.List;
import java.util.Optional;

// Um passo de cálculo: lê valores prontos e produz um resultado. Nunca contém outra operação, por
// isso a ordem de avaliação do programa é a ordem das instruções. Os registros são escritos com o
// nome da interface (Operacao.Conversao) para não confundir com os nós da AST.
public sealed interface Operacao {

    // + - * / % entre dois valores do mesmo tipo: inteiro, duinë, lúmë ou instante.
    record Aritmetica(Binaria.Operador operador, Valor esquerda, Valor direita, Optional<Falha> falha)
            implements Operacao {

        public Aritmetica {
            requireNonNull(falha, "falha");
            exigirMesmoTipo(esquerda, direita);
            if (!operador.aritmetico()) {
                throw new IllegalArgumentException("Operador não aritmético: " + operador);
            }
        }
    }

    record Comparacao(Binaria.Operador operador, Valor esquerda, Valor direita) implements Operacao {

        public Comparacao {
            exigirMesmoTipo(esquerda, direita);
            if (!operador.relacional()) {
                throw new IllegalArgumentException("Operador não relacional: " + operador);
            }
        }
    }

    // - em inteiro (falha com o menor valor da faixa) ou em duinë (não falha).
    record Negativo(Valor valor, Optional<Falha> falha) implements Operacao {

        public Negativo {
            requireNonNull(valor, "valor");
            requireNonNull(falha, "falha");
        }
    }

    // abá
    record NaoLogico(Valor valor) implements Operacao {

        public NaoLogico {
            requireNonNull(valor, "valor");
        }
    }

    record Conversao(TipoSemantico destino, Valor valor, Optional<Falha> falha) implements Operacao {

        public Conversao {
            requireNonNull(destino, "destino");
            requireNonNull(valor, "valor");
            requireNonNull(falha, "falha");
        }
    }

    // 'segundo' só falta no complemento. Nos deslocamentos ele é a quantidade, de qualquer tipo inteiro.
    record Bits(OperacaoBits.Operador operador, TipoInteiro tipo, Valor primeiro, Optional<Valor> segundo,
                Optional<Falha> falha) implements Operacao {

        public Bits {
            requireNonNull(operador, "operador");
            requireNonNull(tipo, "tipo");
            requireNonNull(primeiro, "primeiro");
            requireNonNull(segundo, "segundo");
            requireNonNull(falha, "falha");
        }
    }

    // Confere 0 <= valor < tamanho e devolve o índice pronto para o acesso.
    record Indice(Valor valor, int tamanho, Falha falha) implements Operacao {

        public Indice {
            requireNonNull(valor, "valor");
            requireNonNull(falha, "falha");
        }
    }

    // Leitura de um elemento; o índice já foi conferido.
    record Elemento(Variavel vetor, Valor indice) implements Operacao {

        public Elemento {
            requireNonNull(vetor, "vetor");
            requireNonNull(indice, "indice");
        }
    }

    record Lista(Vetor tipo, List<Valor> elementos) implements Operacao {

        public Lista {
            requireNonNull(tipo, "tipo");
            elementos = List.copyOf(elementos);
        }
    }

    // Fotografa um valor que uma avaliação posterior pode alterar.
    record Copia(Valor valor) implements Operacao {

        public Copia {
            requireNonNull(valor, "valor");
        }
    }

    // vola_canat: recusa quantidade negativa e devolve quantas voltas dar.
    record Contagem(Valor valor, Falha falha) implements Operacao {

        public Contagem {
            requireNonNull(valor, "valor");
            requireNonNull(falha, "falha");
        }
    }

    // As duas metades de um mapa_min: se há byte e qual é.
    record Presenca(Valor opcional) implements Operacao {

        public Presenca {
            requireNonNull(opcional, "opcional");
        }
    }

    record Conteudo(Valor opcional) implements Operacao {

        public Conteudo {
            requireNonNull(opcional, "opcional");
        }
    }

    record LeituraDigital(Variavel recurso) implements Operacao {

        public LeituraDigital {
            requireNonNull(recurso, "recurso");
        }
    }

    record LeituraAnalogica(Variavel recurso) implements Operacao {

        public LeituraAnalogica {
            requireNonNull(recurso, "recurso");
        }
    }

    record LeituraSerial() implements Operacao {
    }

    record Relogio() implements Operacao {
    }

    // Os argumentos de recurso são variáveis da espécie RECURSO ou parâmetros de capacidade.
    record Chamada(String funcao, List<Valor> argumentos) implements Operacao {

        public Chamada {
            requireNonNull(funcao, "funcao");
            argumentos = List.copyOf(argumentos);
        }
    }

    private static void exigirMesmoTipo(Valor esquerda, Valor direita) {
        if (!esquerda.tipo().equals(direita.tipo())) {
            throw new IllegalArgumentException("Operandos de tipos diferentes: " + esquerda.tipo()
                    + " e " + direita.tipo());
        }
    }
}
