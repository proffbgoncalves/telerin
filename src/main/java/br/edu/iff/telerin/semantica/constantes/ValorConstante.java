package br.edu.iff.telerin.semantica.constantes;

import static java.util.Objects.requireNonNull;

import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import java.math.BigInteger;
import java.util.List;

// O valor de uma expressão constante, já calculado na largura e no sinal do seu tipo.
// Os nomes dos registros repetem os de outros pacotes (Inteiro, Duracao, Vetor): escreva
// sempre ValorConstante.Inteiro, ValorConstante.Duracao... para não confundir com a AST.
public sealed interface ValorConstante {

    // O valor sempre está na faixa de 'tipo', exceto no literal sob negação imediata
    // (o 128 de -128 em canat<8>), que nunca é gravado sozinho.
    record Inteiro(BigInteger valor, TipoInteiro tipo) implements ValorConstante {

        public Inteiro {
            requireNonNull(valor, "valor");
            requireNonNull(tipo, "tipo");
        }
    }

    // binary32: o float de Java é IEEE 754 de precisão simples, como o float do Arduino AVR.
    record Real(float valor) implements ValorConstante {
    }

    record Logico(boolean valor) implements ValorConstante {
    }

    // duimë (alto) ou dammë (baixo)
    record Nivel(boolean alto) implements ValorConstante {
    }

    // Duração em milissegundos, de 0 a 4294967295 (uint32_t).
    record Duracao(long milissegundos) implements ValorConstante {
    }

    // O texto como foi escrito, com aspas e escapes: só serve para propagar constantes de texto.
    record Texto(String lexema) implements ValorConstante {

        public Texto {
            requireNonNull(lexema, "lexema");
        }
    }

    // Lista vetorial constante: todos os elementos são constantes.
    record Vetor(List<ValorConstante> elementos) implements ValorConstante {

        public Vetor {
            elementos = List.copyOf(elementos);
        }
    }
}
