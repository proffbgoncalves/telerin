package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

import java.text.Normalizer;

// Nome em um ponto de declaração (variável, constante, função, parâmetro, recurso, vínculo 'han').
// A posição é a do nome, não a do tipo: é onde o diagnóstico de duplicata deve apontar.
public record Identificador(Posicao posicao, String texto) implements No {

    public Identificador {
        requireNonNull(posicao, "posicao");
        // Dois nomes iguais após NFC são o mesmo nome (enunciado, 5.1). A posição continua
        // apontando para o texto original; só o nome guardado é normalizado.
        texto = Normalizer.normalize(requireNonNull(texto, "texto"), Normalizer.Form.NFC);
    }
}
