package br.edu.iff.telerin.semantica;

import static java.util.Objects.requireNonNull;

import br.edu.iff.telerin.ast.Posicao;
import java.util.Comparator;

// Um erro semântico: onde e o quê. O nome do arquivo e a fase entram só na hora de imprimir.
public record Diagnostico(Posicao posicao, String mensagem) implements Comparable<Diagnostico> {

    private static final Comparator<Diagnostico> ORDEM = Comparator
            .comparingInt((Diagnostico d) -> d.posicao.linha())
            .thenComparingInt(d -> d.posicao.coluna())
            .thenComparing(Diagnostico::mensagem);

    public Diagnostico {
        requireNonNull(posicao, "posicao");
        requireNonNull(mensagem, "mensagem");
    }

    // arquivo:linha:coluna: erro semântico: descrição (o mesmo formato do léxico e do sintático)
    public String formatar(String arquivo) {
        return arquivo + ":" + posicao.linha() + ":" + posicao.coluna()
                + ": erro semântico: " + mensagem;
    }

    @Override
    public int compareTo(Diagnostico outro) {
        return ORDEM.compare(this, outro);
    }
}
