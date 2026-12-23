package br.edu.iff.telerin.semantica.nomes;

import br.edu.iff.telerin.ast.Identificador;
import br.edu.iff.telerin.semantica.Diagnostico;
import java.util.Optional;

// Regras sobre o próprio nome, valem para qualquer declaração: recurso, global, função,
// parâmetro, local ou vínculo 'han'.
public final class RegrasDeNomes {

    // Nomes com dois sublinhados são do gerador de código (identificadores reservados de C++).
    // O lexer os aceita; a semântica os rejeita.
    private static final String PREFIXO_RESERVADO = "__";

    private RegrasDeNomes() {
    }

    public static boolean reservado(String nome) {
        return nome.startsWith(PREFIXO_RESERVADO);
    }

    // O problema do nome declarado, se houver.
    public static Optional<Diagnostico> verificar(Identificador nome) {
        if (reservado(nome.texto())) {
            return Optional.of(new Diagnostico(nome.posicao(), "Nome reservado: " + nome.texto()));
        }
        return Optional.empty();
    }
}
