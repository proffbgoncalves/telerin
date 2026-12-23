package br.edu.iff.telerin.geracao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.Fonte;
import org.junit.jupiter.api.Test;

// O texto C++ de cada instrução. O que o código faz quando roda está em testes/geracao.
class GeradorCorpoTest {

    // O corpo de vola, sem o recuo.
    private static String vola(String hauda, String globais, String comandos) {
        String ino = GeradorCpp.gerar(Fonte.ri("hauda cava { " + hauda + " }", globais,
                "minya cava { minya_lambë 9600; }", "vola cava {", comandos, "}"));
        String inicio = "void loop() {\n";
        return ino.substring(ino.indexOf(inicio) + inicio.length(), ino.lastIndexOf('}')).indent(-4);
    }

    private static String vola(String comandos) {
        return vola("", "", comandos);
    }

    @Test
    void operacaoVerificadaLevaAPosicaoDoOperador() {
        assertEquals("""
                int32_t a = 5L;
                const int32_t tel_t1 = tel_multiplica<int32_t>(a, 2L, 6, 7);
                const int32_t tel_t2 = tel_subtrai<int32_t>(tel_t1, a, 6, 11);
                a = tel_t2;
                """, vola("canat a = 5;\na = a * 2 - a;"));
    }

    @Test
    void cadaTipoUsaASuaOperacao() {
        String corpo = vola("""
                canat_min<16> m = 5; duinë r = 1.5; lúmë d = lúmë(1, 2); canat<8> c = 3;
                m = m / 3; r = r / 2.0; d = d + d; c = -c; r = -r;
                m = canat_min<16>(c); m = canat_min<16>(r); r = duinë(m); m = forma_min<16>(m, c);
                m = abá_min<16>(m); m = ye_min<16>(m, 255);
                """);
        for (String trecho : new String[] {"tel_divide<uint16_t>(m, 3U, ", "tel_divide_real(r, 2.0f, ",
            "tel_soma_duracao(d, d, ", "tel_nega<int8_t>(c, ", "= -(r);", "tel_converte<uint16_t, int8_t>(c, ",
            "tel_real_para_inteiro<uint16_t>(r, ", "= float(m);", "tel_desloca_direita<uint16_t, int8_t>(m, c, ",
            "uint16_t(~m)", "uint16_t(m & 255U)"}) {
            assertTrue(corpo.contains(trecho), trecho + " não está em:\n" + corpo);
        }
    }

    @Test
    void continuarSaltaParaAAtualizacaoSoQuandoExisteUma() {
        assertEquals("""
                {
                    uint8_t i = 0U;
                    for (;;) {
                        const bool tel_t1 = i < 3U;
                        if (!tel_t1) { break; }
                        {
                            goto tel_continua1;
                        }
                    tel_continua1:
                        const uint8_t tel_t2 = tel_soma<uint8_t>(i, 1U, 5, 43);
                        i = tel_t2;
                    }
                }
                for (;;) {
                    continue;
                }
                """, vola("vola_delia (canat_min i = 0; i < 3; i = i + 1) cava { vola_minya; }\n"
                + "vola_né né cava { vola_minya; }"));
    }

    @Test
    void lancaDentroDaSelecaoSaiDoLaco() {
        String corpo = vola("vola_né né cava { car_heco 1 cava { car_min 1 cava { lanca; } heco cava { } } }");
        assertFalse(corpo.contains("switch"), corpo);
        assertTrue(corpo.contains("break;"), corpo);
    }

    @Test
    void hardwareESerial() {
        assertEquals("""
                digitalWrite(led, HIGH);
                analogWrite(motor, 7U);
                const uint8_t tel_t1 = uint8_t(digitalRead(botao));
                digitalWrite(led, tel_t1);
                const uint16_t tel_t2 = uint16_t(analogRead(luz));
                tel_imprime_sem_sinal(tel_t2);
                tel_imprime_texto(F("a\\"?\\?="));
                tel_quebra_linha();
                tel_escreve_byte(65U);
                delay(500UL);
                const uint32_t tel_t3 = uint32_t(millis());
                uint32_t t = tel_t3;
                (void)t;
                """, vola("leper_car led = leper(13) : dammë; duinë_car motor = leper(9) : 0;"
                + "leper_duimë botao = leper(2); duinë_mapa luz = leper_duinë(0);", "", """
                ela car_duimë duimë han led; ela car_duinë 7 han motor;
                ela car_duimë mapa_duimë botao han led;
                ela pet mapa_duinë luz; ela pet_lanca "a\\"??="; ela pet_min 65;
                ela lúmë_dammë lúmë(1, 2);
                lúmë<lúmë_min> t = lúmë_min;
                """));
    }

    @Test
    void vetores() {
        assertEquals("""
                tel_vetor<uint8_t, 2> v = {{1U, 2U}};
                (void)v;
                const uint8_t tel_t1 = tel_indice<2, uint8_t>(n, 6, 1);
                v.v[tel_t1] = 9U;
                const tel_vetor<uint8_t, 2> tel_t2 = {{n, 1U}};
                v = tel_t2;
                """, vola("", "canat_min n = 1;", "[canat_min; 2] v = [1, 2];\nv[n] = 9; v = [n, 1];"));
    }

    @Test
    void comparacaoDaVariavelComElaMesma() {
        String corpo = vola("canat a = 1; né_lambë x = a == a; x = a < a; x = a >= a;");
        assertTrue(corpo.contains("(void)a;"), corpo);
        assertTrue(corpo.contains("tel_t1 = true;"), corpo);
        assertTrue(corpo.contains("tel_t2 = false;"), corpo);
        assertTrue(corpo.contains("tel_t3 = true;"), corpo);
    }

    @Test
    void parametroSemUsoNaoGeraAviso() {
        String ino = GeradorCpp.gerar(Fonte.ri("hauda cava { }",
                "car aba_car nada([canat; 2] dados, canat x) cava { x = 1; }", "minya cava { }  vola cava { }"));
        assertTrue(ino.contains("""
                void nada(tel_vetor<int32_t, 2> dados, int32_t x) {
                    (void)dados;
                    (void)x;
                    x = 1L;
                }
                """), ino);
    }
}
