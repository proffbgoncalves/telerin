// Escrito à mão, para testar o próprio simulador: um botão com pull-up liga o LED e avisa pela serial.
const uint8_t botao = 2;
const uint8_t led = 13;

void setup() {
    digitalWrite(led, LOW);
    pinMode(led, OUTPUT);
    pinMode(botao, INPUT_PULLUP);
    Serial.begin(9600);
}

void loop() {
    if (digitalRead(botao) == LOW) {
        digitalWrite(led, HIGH);
        Serial.print(F("ligado"));
        Serial.write(uint8_t(10));
    } else {
        digitalWrite(led, LOW);
    }
    delay(50);
}
