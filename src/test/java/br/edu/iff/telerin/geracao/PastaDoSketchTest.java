package br.edu.iff.telerin.geracao;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PastaDoSketchTest {

    @ParameterizedTest
    @CsvSource({"botao.tel, botao", "01_led.tel, 01_led", "botão.tel, botao", "meu programa.tel, meu_programa",
        "versao.2.tel, versao.2", "_oculto.tel, n_oculto", "-x.tel, n-x", ".tel, n", "sem_extensao, sem_extensao"})
    void nomeAceitoPelaIde(String arquivo, String esperado) {
        assertEquals(esperado, PastaDoSketch.nomeDoSketch(arquivo));
    }

    @Test
    void nomeLongoECortado() {
        assertEquals("a".repeat(63), PastaDoSketch.nomeDoSketch("a".repeat(80) + ".tel"));
    }

    @Test
    void gravaOInoEOSuporteLadoALado(@TempDir Path saida) throws IOException {
        new PastaDoSketch(saida, Path.of("fontes", "botão.tel")).gravar("// código\n");
        Path pasta = saida.resolve("botao");
        try (Stream<Path> arquivos = Files.list(pasta);
                InputStream suporte = PastaDoSketch.class.getResourceAsStream("/arduino/telerin_rt.h")) {
            assertEquals(Set.of("botao.ino", "telerin_rt.h"),
                    arquivos.map(arquivo -> arquivo.getFileName().toString()).collect(Collectors.toSet()));
            assertArrayEquals(suporte.readAllBytes(), Files.readAllBytes(pasta.resolve("telerin_rt.h")));
        }
        assertEquals("// código\n", Files.readString(pasta.resolve("botao.ino")));
    }

    @Test
    void pastaEArquivoTemOMesmoNome() {
        assertEquals(Path.of("saida", "botao", "botao.ino"),
                new PastaDoSketch(Path.of("saida"), Path.of("fontes", "botão.tel")).ino());
    }
}
