// Execução simulada de um .ino: lê as entradas do teste, chama setup() e loop() e imprime os
// eventos na ordem em que acontecem.
#include "Arduino.h"

#include <deque>
#include <fstream>
#include <iostream>
#include <map>
#include <sstream>
#include <string>

SerialSimulada Serial;

namespace {

const int NADA = -1;

long voltas = 1;
std::map<int, std::deque<int>> entradas;  // por pino físico; o último valor se repete
std::deque<int> bytesDaSerial;            // cada Serial.read() consome um; NADA é "sem byte"
uint32_t relogio = 0;
uint32_t passoDoRelogio = 1;  // avança a cada millis(), para que uma espera ativa termine
bool serialIniciada = false;
std::string linhaDaSerial;

// Bytes vizinhos saem numa linha só, até o LF ou até outro evento.
void fecharLinhaDaSerial() {
    if (!linhaDaSerial.empty()) {
        std::cout << "serial \"" << linhaDaSerial << "\"\n";
        linhaDaSerial.clear();
    }
}

std::ostream &evento() {
    fecharLinhaDaSerial();
    return std::cout;
}

[[noreturn]] void encerrar(const char *motivo) {
    evento() << motivo << std::endl;
    std::exit(0);
}

[[noreturn]] void recusar(const std::string &motivo) {
    evento() << std::flush;
    std::cerr << "simulador: " << motivo << std::endl;
    std::exit(3);
}

int lerEntrada(int pino, int padrao) {
    std::deque<int> &valores = entradas[pino];
    if (valores.empty()) {
        return padrao;
    }
    int valor = valores.front();
    if (valores.size() > 1) {
        valores.pop_front();
    }
    return valor;
}

void lerArquivo(const char *caminho) {
    std::ifstream arquivo(caminho);
    if (!arquivo) {
        recusar(std::string("não abriu ") + caminho);
    }
    std::string linha;
    while (std::getline(arquivo, linha)) {
        std::istringstream campos(linha.substr(0, linha.find('#')));
        std::string nome;
        if (!(campos >> nome)) {
            continue;
        }
        if (nome == "voltas") {
            campos >> voltas;
        } else if (nome == "relogio") {
            campos >> relogio >> passoDoRelogio;
        } else if (nome == "digital" || nome == "analogica") {
            int pino = 0;
            campos >> pino;
            for (int valor = 0; campos >> valor;) {
                entradas[nome == "analogica" ? A0 + pino : pino].push_back(valor);
            }
        } else if (nome == "serial") {
            for (std::string valor; campos >> valor;) {
                bytesDaSerial.push_back(valor == "-" ? NADA : std::stoi(valor));
            }
            campos.clear();
            campos.setstate(std::ios::eofbit);
        } else {
            recusar("entrada desconhecida: " + linha);
        }
        if (!campos.eof() && !(campos >> std::ws).eof()) {
            recusar("entrada malformada: " + linha);
        }
    }
}

void exigirSerial() {
    if (!serialIniciada) {
        recusar("serial usada antes de Serial.begin");
    }
}

size_t escreverTexto(const std::string &texto) {
    for (char c : texto) {
        Serial.write(static_cast<uint8_t>(c));
    }
    return texto.size();
}

}  // namespace

void pinMode(uint8_t pino, uint8_t modo) {
    const char *nomes[] = {"INPUT", "OUTPUT", "INPUT_PULLUP"};
    evento() << "modo " << int(pino) << " " << nomes[modo] << "\n";
}

void digitalWrite(uint8_t pino, uint8_t nivel) {
    evento() << "escreve " << int(pino) << " " << (nivel == LOW ? "LOW" : "HIGH") << "\n";
}

int digitalRead(uint8_t pino) {
    int nivel = lerEntrada(pino, LOW);
    evento() << "le " << int(pino) << " " << (nivel == LOW ? "LOW" : "HIGH") << "\n";
    return nivel;
}

int analogRead(uint8_t pino) {
    int valor = lerEntrada(pino, 0);
    evento() << "adc " << int(pino) << " " << valor << "\n";
    return valor;
}

void analogWrite(uint8_t pino, int valor) {
    evento() << "pwm " << int(pino) << " " << valor << "\n";
}

unsigned long millis() {
    uint32_t agora = relogio;
    relogio += passoDoRelogio;
    return agora;
}

void delay(unsigned long milissegundos) {
    evento() << "espera " << milissegundos << "\n";
    relogio += static_cast<uint32_t>(milissegundos);
}

void yield() {
    encerrar("parado");
}

void SerialSimulada::begin(unsigned long taxa) {
    evento() << "serial inicia " << taxa << "\n";
    serialIniciada = true;
}

int SerialSimulada::read() {
    exigirSerial();
    int valor = NADA;
    if (!bytesDaSerial.empty()) {
        valor = bytesDaSerial.front();
        bytesDaSerial.pop_front();
    }
    if (valor == NADA) {
        evento() << "recebe nada\n";
    } else {
        evento() << "recebe " << valor << "\n";
    }
    return valor;
}

size_t SerialSimulada::write(uint8_t valor) {
    exigirSerial();
    if (valor == '\n') {
        linhaDaSerial += "\\n";
        fecharLinhaDaSerial();
    } else if (valor == '"' || valor == '\\') {
        linhaDaSerial += '\\';
        linhaDaSerial += static_cast<char>(valor);
    } else if (valor >= 0x20 && valor < 0x7F) {
        linhaDaSerial += static_cast<char>(valor);
    } else {
        const char *digitos = "0123456789ABCDEF";
        linhaDaSerial += "\\x";
        linhaDaSerial += digitos[valor >> 4];
        linhaDaSerial += digitos[valor & 0x0F];
    }
    return 1;
}

size_t SerialSimulada::print(const __FlashStringHelper *texto) {
    return escreverTexto(reinterpret_cast<const char *>(texto));
}

size_t SerialSimulada::print(long valor) {
    return escreverTexto(std::to_string(valor));
}

size_t SerialSimulada::print(unsigned long valor) {
    return escreverTexto(std::to_string(valor));
}

// Mesma conta de Print::printFloat do core AVR, em binary32 (lá, double também tem 32 bits): soma
// meia unidade da última casa e trunca. Por isso o resultado pode diferir do printf.
size_t SerialSimulada::print(double valor, int casas) {
    float numero = static_cast<float>(valor);
    if (isnan(numero)) {
        return escreverTexto("nan");
    }
    if (isinf(numero)) {
        return escreverTexto("inf");
    }
    if (numero > 4294967040.0f || numero < -4294967040.0f) {
        return escreverTexto("ovf");
    }
    std::string texto;
    if (numero < 0.0f) {
        texto += '-';
        numero = -numero;
    }
    float meia = 0.5f;
    for (int i = 0; i < casas; i++) {
        meia /= 10.0f;
    }
    numero += meia;
    uint32_t inteira = static_cast<uint32_t>(numero);
    float resto = numero - static_cast<float>(inteira);
    texto += std::to_string(inteira) + ".";
    for (int i = 0; i < casas; i++) {
        resto *= 10.0f;
        int digito = static_cast<int>(resto);
        texto += static_cast<char>('0' + digito);
        resto -= static_cast<float>(digito);
    }
    return escreverTexto(texto);
}

int main(int argc, char **argv) {
    if (argc > 1) {
        lerArquivo(argv[1]);
    }
    setup();
    for (long volta = 1; volta <= voltas; volta++) {
        evento() << "volta " << volta << "\n";
        loop();
    }
    encerrar("fim");
}
