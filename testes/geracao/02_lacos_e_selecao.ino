// Gerado pelo compilador Telerin. Alterações aqui se perdem na próxima compilação.
#define TEL_USA_SERIAL
#include "telerin_rt.h"

const uint8_t led = 13;

const uint8_t limite = 3U;

uint8_t somar(uint8_t primeiro, uint8_t segundo);
void mostrar(uint8_t valor);

void tel_desligar_saidas() {
    digitalWrite(led, LOW);
}

uint8_t somar(uint8_t primeiro, uint8_t segundo) {
    const uint8_t tel_t1 = tel_soma<uint8_t>(primeiro, segundo, 10, 19);
    return tel_t1;
}

void mostrar(uint8_t valor) {
    tel_imprime_sem_sinal(valor);
    tel_quebra_linha();
}

void setup() {
    digitalWrite(led, LOW);
    pinMode(led, OUTPUT);
    tel_iniciar_serial(9600UL);
}

void loop() {
    tel_vetor<uint8_t, 3> valores = {{1U, 2U, 3U}};
    {
        uint8_t indice = 0U;
        for (;;) {
            const bool tel_t1 = indice < limite;
            if (!tel_t1) { break; }
            {
                const bool tel_t2 = indice == 1U;
                if (tel_t2) {
                    goto tel_continua1;
                }
                const uint8_t tel_t3 = tel_indice<3, uint8_t>(indice, 31, 21);
                const uint8_t tel_t4 = valores.v[tel_t3];
                mostrar(tel_t4);
            }
        tel_continua1:
            const uint8_t tel_t5 = tel_soma<uint8_t>(indice, 1U, 26, 29);
            indice = tel_t5;
        }
    }
    const uint8_t tel_t6 = somar(1U, 1U);
    uint8_t valor = tel_t6;
    const bool tel_t7 = valor == 2U;
    if (tel_t7) {
        digitalWrite(led, HIGH);
    } else {
        digitalWrite(led, LOW);
    }
    for (;;) {
        const uint8_t tel_t8 = tel_subtrai<uint8_t>(valor, 1U, 46, 23);
        valor = tel_t8;
        const bool tel_t9 = valor > 0U;
        if (!tel_t9) { break; }
    }
    for (;;) {
        mostrar(valor);
        break;
    }
    uint32_t tel_t10 = tel_contagem<int32_t>(2L, 54, 16);
    for (;;) {
        const bool tel_t11 = tel_t10 != 0UL;
        if (!tel_t11) { break; }
        tel_imprime_texto(F("Ola"));
        tel_quebra_linha();
        const uint32_t tel_t12 = tel_t10 - 1UL;
        tel_t10 = tel_t12;
    }
    delay(1000UL);
}
