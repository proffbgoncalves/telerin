package br.edu.iff.telerin.geracao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.Fonte;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class GeradorCppTest {

    @Test
    void recursosEGlobais() {
        assertEquals("""
                // Gerado pelo compilador Telerin. Alterações aqui se perdem na próxima compilação.
                #include "telerin_rt.h"

                const uint8_t led = 13;
                const uint8_t motor = 9;
                const uint8_t chave = 4;
                const uint8_t botao = 2;
                const uint8_t sensor = A0 + 3;

                const int32_t LIMITE = 40000L;
                const tel_vetor<uint8_t, 3> TABELA = {{1U, 2U, 255U}};
                int32_t menor = (-2147483647L - 1);
                int16_t curto = (-32767 - 1);
                int8_t minimo = -128;
                uint32_t maior = 4294967295UL;
                float media = -1.5f;
                bool ligado = true;
                uint8_t nivel = HIGH;
                uint32_t pausa = 500UL;

                void tel_desligar_saidas() {
                    digitalWrite(led, LOW);
                    analogWrite(motor, 0);
                }

                void setup() {
                    digitalWrite(led, HIGH);
                    pinMode(led, OUTPUT);
                    digitalWrite(motor, LOW);
                    pinMode(motor, OUTPUT);
                    analogWrite(motor, 7U);
                    pinMode(chave, INPUT);
                    pinMode(botao, INPUT_PULLUP);
                    pinMode(sensor, INPUT);
                }

                void loop() {
                }
                """, GeradorCpp.gerar(Fonte.ri(
                "hauda cava { leper_car led = leper(13) : duimë; duinë_car motor = leper(9) : 7;",
                "leper_mapa chave = leper(4); leper_duimë botao = leper(2); duinë_mapa sensor = leper_duinë(3); }",
                "glanna canat LIMITE = 40000; glanna [canat_min; 3] TABELA = [1, 2, 255]; glanna lambë OI = \"oi\";",
                "canat menor = -2147483648; canat<16> curto = -32768; canat<8> minimo = -128;",
                "canat_min<32> maior = 4294967295; duinë media = -1.5; né_lambë ligado = né;",
                "duimë_dammë nivel = duimë; lúmë pausa = lúmë(1, 2);",
                "minya cava { }  vola cava { }")));
    }

    // Critério de aceite da #28: em cada saída, o nível inicial vem antes de o pino virar saída.
    @Test
    void saidaRecebeONivelAntesDoPinMode() {
        String ino = GeradorCpp.gerar(Fonte.ri("hauda cava { leper_car a = leper(13) : duimë;",
                "leper_car b = leper(12) : dammë; duinë_car c = leper(44) : 255; }", "minya cava { }  vola cava { }"));
        int setup = ino.indexOf("void setup()");
        for (String pino : List.of("a", "b", "c")) {
            int nivel = ino.indexOf("    digitalWrite(" + pino + ", ", setup);
            int saida = ino.indexOf("    pinMode(" + pino + ", OUTPUT);", setup);
            assertTrue(nivel > setup && nivel < saida, ino);
        }
        assertTrue(ino.indexOf("pinMode(c, OUTPUT);") < ino.indexOf("analogWrite(c, 255U);"), ino);
    }

    // O instante global adiado nasce zerado e recebe o valor em minya (22.2).
    @Test
    void instanteGlobalSemInicializadorNasceZerado() {
        String ino = GeradorCpp.gerar(Fonte.ri("hauda cava { }", "lúmë<lúmë_min> inicio;",
                "minya cava { inicio = lúmë_min; }  vola cava { }"));
        assertTrue(ino.contains("\nuint32_t inicio = 0;\n"), ino);
        assertTrue(ino.indexOf("inicio = 0;") < ino.indexOf("void setup()"), ino);
    }

    private static final String COM_FUNCOES = String.join("\n",
            "hauda cava { leper_car led = leper(13) : dammë; duinë_car motor = leper(9) : 0; }",
            "[canat; 2] base = [1, 2];",
            "car aba_car usa() cava { ela liga(led, motor); }",
            "car aba_car liga(leper_car saida, duinë_car pwm) cava {",
            "    ela car_duimë duimë han saida; ela car_duinë 3 han pwm; }",
            "car [canat; 2] dobra([canat; 2] v) cava { auta v; }",
            "car mapa_min le() cava { auta mapa; }",
            "minya cava { minya_lambë 9600; ela usa(); }",
            "vola cava { ela liga(led, motor); }");

    // Parâmetros de capacidade são o número do pino; vetores vão numa struct, por valor, nunca T[].
    @Test
    void prototiposVemAntesDeQualquerFuncao() {
        String ino = GeradorCpp.gerar(Fonte.ri(COM_FUNCOES));
        String prototipos = """

                void usa();
                void liga(uint8_t saida, uint8_t pwm);
                tel_vetor<int32_t, 2> dobra(tel_vetor<int32_t, 2> v);
                tel_opcional le();

                """;
        assertTrue(ino.contains("tel_vetor<int32_t, 2> base = {{1L, 2L}};\n" + prototipos), ino);
        assertTrue(ino.indexOf(prototipos) < ino.indexOf("void usa() {"), ino);
    }

    @Test
    void setupConfiguraOsPinosEDepoisExecutaMinya() {
        String ino = GeradorCpp.gerar(Fonte.ri(COM_FUNCOES));
        assertTrue(ino.startsWith("""
                // Gerado pelo compilador Telerin. Alterações aqui se perdem na próxima compilação.
                #define TEL_USA_SERIAL
                #include "telerin_rt.h"
                """), ino);
        assertTrue(ino.endsWith("""

                void setup() {
                    digitalWrite(led, LOW);
                    pinMode(led, OUTPUT);
                    digitalWrite(motor, LOW);
                    pinMode(motor, OUTPUT);
                    analogWrite(motor, 0U);
                    tel_iniciar_serial(9600UL);
                    usa();
                }

                void loop() {
                    liga(led, motor);
                }
                """), ino);
    }

    private static Stream<Path> programasValidos() throws IOException {
        List<Path> todos = new ArrayList<>();
        for (String pasta : List.of("testes/semantico/validos", "testes/geracao")) {
            try (Stream<Path> arquivos = Files.list(Path.of(pasta))) {
                arquivos.filter(arquivo -> arquivo.toString().endsWith(".tel")).sorted().forEach(todos::add);
            }
        }
        return todos.stream();
    }

    // Todo nome que aparece no corpo precisa estar no mapa de nomes, senão a geração para.
    @ParameterizedTest
    @MethodSource("programasValidos")
    void todoProgramaValidoGeraSetupELoop(Path arquivo) throws IOException {
        String ino = GeradorCpp.gerar(Fonte.ri(Files.readString(arquivo)));
        assertTrue(ino.contains("\nvoid setup() {\n") && ino.contains("\nvoid loop() {\n"), ino);
    }

    @Test
    void programaVazio() {
        assertEquals("""
                // Gerado pelo compilador Telerin. Alterações aqui se perdem na próxima compilação.
                #include "telerin_rt.h"

                void tel_desligar_saidas() {
                }

                void setup() {
                }

                void loop() {
                }
                """, GeradorCpp.gerar(Fonte.ri("hauda cava { }  minya cava { }  vola cava { }")));
    }
}
