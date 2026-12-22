package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

import java.text.Normalizer;

// Uso de um nome (variável, constante, parâmetro ou recurso). A resolução é da semântica.
public record Nome(Posicao posicao, String texto) implements Alvo {

    public Nome {
        requireNonNull(posicao, "posicao");
        // Dois nomes iguais após NFC são o mesmo nome (enunciado, 5.1). A posição continua
        // apontando para o texto original; só o nome guardado é normalizado.
        texto = Normalizer.normalize(requireNonNull(texto, "texto"), Normalizer.Form.NFC);
    }
}
