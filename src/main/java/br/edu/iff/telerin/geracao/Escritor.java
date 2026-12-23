package br.edu.iff.telerin.geracao;

// Texto C++ com recuo. As linhas terminam sempre em LF, para o arquivo gerado ser igual em todo sistema.
final class Escritor {

    private static final String RECUO = "    ";

    private final StringBuilder texto = new StringBuilder();
    private int nivel;

    void linha(String linha) {
        if (!linha.isEmpty()) {
            this.texto.append(RECUO.repeat(this.nivel)).append(linha);
        }
        this.texto.append('\n');
    }

    void linha(String formato, Object... partes) {
        this.linha(String.format(formato, partes));
    }

    void abrir(String cabecalho) {
        this.linha(cabecalho.isEmpty() ? "{" : cabecalho + " {");
        this.nivel++;
    }

    // } cabecalho {
    void continuar(String cabecalho) {
        this.nivel--;
        this.linha("} " + cabecalho + " {");
        this.nivel++;
    }

    void fechar() {
        this.nivel--;
        this.linha("}");
    }

    // Rótulo de goto, um nível para fora do bloco.
    void rotulo(String nome) {
        this.nivel--;
        this.linha(nome + ":");
        this.nivel++;
    }

    String texto() {
        return this.texto.toString();
    }
}
