// A seção 19.2 do enunciado descreve o Arduino C++ em texto, sem listagem; este é esse texto escrito
// à mão. Deve produzir os mesmos eventos do par testes/geracao/03_botao_adc_e_pwm, gerado pelo
// compilador, com a mesma entrada.
const uint8_t botao = 2;
const uint8_t sensor = A0;
const uint8_t motor = 3;

// Recebe a referência do pino e chama analogWrite.
void ajustar(uint8_t saida, uint8_t intensidade) {
    analogWrite(saida, intensidade);
}

void setup() {
    pinMode(botao, INPUT_PULLUP);  // Pino 2 com pull-up.
    pinMode(sensor, INPUT);        // A0 sem pull-up.
    digitalWrite(motor, LOW);      // Pino 3: LOW, OUTPUT e analogWrite(3, 0).
    pinMode(motor, OUTPUT);
    analogWrite(motor, 0);
    Serial.begin(9600);
}

void loop() {
    uint16_t leitura = analogRead(sensor);
    uint8_t potencia = leitura / 4;  // 0 a 1023 vira 0 a 255 por divisão inteira.
    if (digitalRead(botao) == LOW) {
        ajustar(motor, potencia);
    } else {
        ajustar(motor, 0);
    }
    int recebido = Serial.read();  // Uma única leitura; sem byte, devolve -1.
    if (recebido >= 0) {
        Serial.write(uint8_t(recebido));  // Devolvido sem formatação.
    }
    delay(10);
}
