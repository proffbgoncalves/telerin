// Gerado pelo compilador Telerin. Alterações aqui se perdem na próxima compilação.
#define TEL_USA_SERIAL
#include "telerin_rt.h"

const uint8_t botao = 2;
const uint8_t sensor = A0 + 0;
const uint8_t motor = 3;

void ajustar(uint8_t saida, uint8_t intensidade);

void tel_desligar_saidas() {
    analogWrite(motor, 0);
}

void ajustar(uint8_t saida, uint8_t intensidade) {
    analogWrite(saida, intensidade);
}

void setup() {
    pinMode(botao, INPUT_PULLUP);
    pinMode(sensor, INPUT);
    digitalWrite(motor, LOW);
    pinMode(motor, OUTPUT);
    analogWrite(motor, 0U);
    tel_iniciar_serial(9600UL);
}

void loop() {
    const uint16_t tel_t1 = uint16_t(analogRead(sensor));
    uint16_t leitura = tel_t1;
    const uint16_t tel_t2 = tel_divide<uint16_t>(leitura, 4U, 16, 44);
    const uint8_t tel_t3 = tel_converte<uint8_t, uint16_t>(tel_t2, 16, 26);
    uint8_t potencia = tel_t3;
    const uint8_t tel_t4 = uint8_t(digitalRead(botao));
    const bool tel_t5 = tel_t4 == LOW;
    if (tel_t5) {
        ajustar(motor, potencia);
    } else {
        ajustar(motor, 0U);
    }
    const tel_opcional tel_t6 = tel_ler_serial();
    const bool tel_t7 = tel_t6.presente;
    if (tel_t7) {
        const uint8_t recebido = tel_t6.valor;
        tel_escreve_byte(recebido);
    }
    delay(10UL);
}
