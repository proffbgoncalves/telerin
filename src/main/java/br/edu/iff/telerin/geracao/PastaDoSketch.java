package br.edu.iff.telerin.geracao;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

// Onde o resultado é gravado: saida/nome/nome.ino e, ao lado, telerin_rt.h. A IDE do Arduino exige
// que a pasta e o .ino tenham o mesmo nome. Nenhum outro arquivo é tocado.
public final class PastaDoSketch {

    private static final String SUPORTE = "telerin_rt.h";
    private static final int MAIOR_NOME = 63; // limite da IDE do Arduino

    private final Path pasta;
    private final Path ino;

    public PastaDoSketch(Path saida, Path fonte) {
        Path arquivo = fonte.getFileName(); // nulo quando o caminho é a raiz
        String nome = nomeDoSketch(arquivo == null ? "" : arquivo.toString());
        this.pasta = saida.resolve(nome);
        this.ino = this.pasta.resolve(nome + ".ino");
    }

    public Path ino() {
        return this.ino;
    }

    // Chamado antes de ler o .tel: se a compilação falhar, não sobra um .ino de outra compilação.
    public void apagarAnterior() throws IOException {
        if (Files.isDirectory(this.ino, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException(this.ino + " é uma pasta");
        }
        Files.deleteIfExists(this.ino);
    }

    // O .ino é o último a aparecer; se a gravação falhar, ele é apagado em vez de ficar pela metade.
    public void gravar(String codigo) throws IOException {
        Files.createDirectories(this.pasta);
        try (InputStream suporte = PastaDoSketch.class.getResourceAsStream("/arduino/" + SUPORTE)) {
            if (suporte == null) {
                throw new IOException("recurso " + SUPORTE + " não encontrado");
            }
            Files.copy(suporte, this.pasta.resolve(SUPORTE), StandardCopyOption.REPLACE_EXISTING);
        }
        try {
            Files.write(this.ino, codigo.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            Files.deleteIfExists(this.ino);
            throw e;
        }
    }

    // A IDE só aceita letras e dígitos ASCII, '_', '-' e '.', começando por letra ou dígito.
    static String nomeDoSketch(String arquivo) {
        String semExtensao = arquivo.endsWith(".tel") ? arquivo.substring(0, arquivo.length() - 4) : arquivo;
        String nome = Nomes.ascii(semExtensao).replaceAll("[^A-Za-z0-9_.-]", "_");
        if (!nome.matches("[A-Za-z0-9].*")) {
            nome = "n" + nome;
        }
        nome = nome.substring(0, Math.min(nome.length(), MAIOR_NOME));
        return nome.replaceAll("\\.+$", "");
    }
}
