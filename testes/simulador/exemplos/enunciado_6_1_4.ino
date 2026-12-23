// Paralelo Arduino C++ da seção 6.1.4 do enunciado, copiado como está. Deve produzir os mesmos
// eventos do par testes/geracao/01_calculos_e_serial, gerado pelo compilador.
float media(float primeiro, float segundo) {
    return (primeiro + segundo) / 2.0f;
}
void setup() {
    Serial.begin(9600);
    float temperatura = media(21.5f, 22.5f);
    Serial.print(temperatura, 2); // Duas casas decimais.
    Serial.write(10); // Quebra LF.
}
void loop() {}
