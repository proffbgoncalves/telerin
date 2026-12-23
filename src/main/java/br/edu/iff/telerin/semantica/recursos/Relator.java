package br.edu.iff.telerin.semantica.recursos;

import br.edu.iff.telerin.ast.No;
import br.edu.iff.telerin.semantica.Diagnostico;
import java.util.ArrayList;
import java.util.List;

// Onde as regras de recursos anotam o que encontram: um só lugar para o "erro na posição deste nó".
final class Relator {

    private final List<Diagnostico> problemas = new ArrayList<>();

    void reportar(No no, String mensagem) {
        this.reportar(new Diagnostico(no.posicao(), mensagem));
    }

    void reportar(Diagnostico diagnostico) {
        this.problemas.add(diagnostico);
    }

    List<Diagnostico> problemas() {
        return List.copyOf(this.problemas);
    }
}
