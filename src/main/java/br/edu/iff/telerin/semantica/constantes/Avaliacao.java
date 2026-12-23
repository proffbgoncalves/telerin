package br.edu.iff.telerin.semantica.constantes;

import static java.util.Objects.requireNonNull;

// O resultado de calcular uma operação constante: um valor, ou o motivo de ela ser inválida.
// Quem chama decide a posição do diagnóstico; o avaliador só conhece valores.
public sealed interface Avaliacao {

    record Valor(ValorConstante valor) implements Avaliacao {

        public Valor {
            requireNonNull(valor, "valor");
        }
    }

    record Falha(String mensagem) implements Avaliacao {

        public Falha {
            requireNonNull(mensagem, "mensagem");
        }
    }

    static Avaliacao ok(ValorConstante valor) {
        return new Valor(valor);
    }

    static Avaliacao falha(String mensagem) {
        return new Falha(mensagem);
    }
}
