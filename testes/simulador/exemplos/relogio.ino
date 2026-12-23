// Escrito à mão, para testar o próprio simulador sem o gerador: ADC, PWM, bytes recebidos, relógio
// virtual com espera ativa e impressão de números. Usa uint32_t, e não unsigned long, porque no
// Linux unsigned long tem 64 bits e a conta com millis() não daria a volta como no Mega.
const uint8_t sensor = A0;
const uint8_t motor = 9;

void setup() {
    digitalWrite(motor, LOW);
    pinMode(motor, OUTPUT);
    analogWrite(motor, 0);
    pinMode(sensor, INPUT);
    Serial.begin(115200);
}

void loop() {
    int leitura = analogRead(sensor);
    analogWrite(motor, leitura / 4);
    int recebido = Serial.read();
    if (recebido >= 0) {
        Serial.write(uint8_t(recebido));
        Serial.write(uint8_t(10));
    }
    Serial.print(leitura * 5.0 / 1023.0, 2);  // Tensão no pino, em volts.
    Serial.write(uint8_t(10));

    // Espera ativa de 5 ms: só termina porque cada leitura de millis() avança o relógio.
    uint32_t inicio = millis();
    uint32_t leituras = 0;
    while (uint32_t(millis() - inicio) < 5) {
        leituras++;
    }
    Serial.print(inicio);
    Serial.write(uint8_t(' '));
    Serial.print(leituras);
    Serial.write(uint8_t(10));
    delay(1000);
}
