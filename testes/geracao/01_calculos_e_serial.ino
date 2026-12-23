// Gerado pelo compilador Telerin. Alterações aqui se perdem na próxima compilação.
#define TEL_USA_SERIAL
#include "telerin_rt.h"

float media(float primeiro, float segundo);

void tel_desligar_saidas() {
}

float media(float primeiro, float segundo) {
    const float tel_t1 = tel_soma_real(primeiro, segundo, 5, 20);
    const float tel_t2 = tel_divide_real(tel_t1, 2.0f, 5, 31);
    return tel_t2;
}

void setup() {
    tel_iniciar_serial(9600UL);
    const float tel_t1 = media(21.5f, 22.5f);
    float temperatura = tel_t1;
    tel_imprime_real(temperatura);
    tel_quebra_linha();
}

void loop() {
}
