package br.edu.iff.telerin.geracao;

import static org.junit.jupiter.api.Assertions.assertEquals;

import br.edu.iff.telerin.Fonte;
import org.junit.jupiter.api.Test;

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
