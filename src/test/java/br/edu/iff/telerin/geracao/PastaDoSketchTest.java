package br.edu.iff.telerin.geracao;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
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
    void pastaEArquivoTemOMesmoNome() {
        assertEquals(Path.of("saida", "botao", "botao.ino"),
                new PastaDoSketch(Path.of("saida"), Path.of("fontes", "botão.tel")).ino());
    }
}
