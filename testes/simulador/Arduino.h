// Arduino falso para testar no PC o código gerado: as mesmas funções do core AVR que o gerador usa,
// com as assinaturas do core, mas cada ação vira uma linha na saída padrão. Entradas, limites e
// formato em README.md.
#ifndef TEL_SIMULADOR_ARDUINO_H
#define TEL_SIMULADOR_ARDUINO_H

#include <math.h>
#include <stddef.h>
#include <stdint.h>
#include <stdlib.h>

#define HIGH 0x1
#define LOW 0x0
#define INPUT 0x0
#define OUTPUT 0x1
#define INPUT_PULLUP 0x2
#define DEC 10
// No Mega, as entradas analógicas A0 a A15 são os pinos 54 a 69.
#define A0 54

// No AVR, F() deixa o texto na memória de programa e muda o tipo do ponteiro. Aqui só o tipo muda.
class __FlashStringHelper;
#define F(texto) (reinterpret_cast<const __FlashStringHelper *>(texto))

void pinMode(uint8_t pino, uint8_t modo);
void digitalWrite(uint8_t pino, uint8_t nivel);
int digitalRead(uint8_t pino);
int analogRead(uint8_t pino);
void analogWrite(uint8_t pino, int valor);
unsigned long millis();
void delay(unsigned long milissegundos);
// Chamada em laço por quem parou de vez: encerra a simulação.
void yield();

// Os mesmos print da classe Print do core, para que um .ino escrito à mão compile do mesmo jeito.
// Só a base DEC é simulada. long e unsigned long têm as versões de um argumento separadas porque
// testes/execucao/telerin_rt_test.cpp, que usa este cabeçalho com uma Serial própria, define só
// essas (além de begin, read, write, print de F() e de real).
class SerialSimulada {
public:
    void begin(unsigned long taxa);
    int read();
    size_t write(uint8_t valor);
    size_t print(const __FlashStringHelper *texto);
    size_t print(const char texto[]);
    size_t print(char caractere);
    size_t print(unsigned char valor, int base = DEC);
    size_t print(int valor, int base = DEC);
    size_t print(unsigned int valor, int base = DEC);
    size_t print(long valor);
    size_t print(long valor, int base);
    size_t print(unsigned long valor);
    size_t print(unsigned long valor, int base);
    size_t print(double valor, int casas = 2);
};

extern SerialSimulada Serial;

void setup();
void loop();

#endif
