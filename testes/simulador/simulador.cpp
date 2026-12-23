// Execução simulada de um .ino: lê as entradas do teste, chama setup() e loop() e imprime os
// eventos na ordem em que acontecem.
#include "Arduino.h"

#include <cerrno>
#include <cmath>
#include <cstdio>
#include <deque>
#include <fstream>
#include <iostream>
#include <map>
#include <sstream>
#include <string>

#ifdef _WIN32
#include <fcntl.h>
#include <io.h>
#endif

SerialSimulada Serial;

namespace {

const int NADA = -1;
const int CANAIS_ADC = 16;           // A0 a A15
const int MAIOR_LEITURA_ADC = 1023;  // ADC de 10 bits
// Eventos e bytes enviados. Passar disso é quase sempre um laço sem fim dentro de setup() ou loop():
// para antes de encher o disco, em vez de esperar o timeout.
const long LIMITE_DE_ACOES = 1000000;

long voltas = 1;
std::map<int, std::deque<int>> entradas;  // por pino físico; o último valor se repete
std::deque<int> bytesDaSerial;            // cada Serial.read() consome um; NADA é "sem byte"
uint32_t relogio = 0;
uint32_t passoDoRelogio = 1;  // avança a cada millis(), para que uma espera ativa termine
bool serialIniciada = false;
std::string linhaDaSerial;
long acoes = 0;

// Os eventos vão para stdout por fwrite. No Windows, o cout do MinGW troca \n por \r\n mesmo com
// stdout em modo binário, e então nada bateria com o .esperado.
class SaidaPorFwrite : public std::streambuf {
protected:
    int_type overflow(int_type c) override {
        if (traits_type::eq_int_type(c, traits_type::eof())) {
            return traits_type::not_eof(c);
        }
        char caractere = traits_type::to_char_type(c);
        return std::fwrite(&caractere, 1, 1, stdout) == 1 ? c : traits_type::eof();
    }
    std::streamsize xsputn(const char *texto, std::streamsize tamanho) override {
        return static_cast<std::streamsize>(
            std::fwrite(texto, 1, static_cast<size_t>(tamanho), stdout));
    }
    int sync() override {
        return std::fflush(stdout) == 0 ? 0 : -1;
    }
};

SaidaPorFwrite bufferDaSaida;
std::ostream saida(&bufferDaSaida);

// Bytes vizinhos saem numa linha só, até o LF ou até outro evento.
void fecharLinhaDaSerial() {
    if (!linhaDaSerial.empty()) {
        saida << "serial \"" << linhaDaSerial << "\"\n";
        linhaDaSerial.clear();
    }
}

[[noreturn]] void recusar(const std::string &motivo) {
    fecharLinhaDaSerial();
    saida << std::flush;
    std::cerr << "simulador: " << motivo << std::endl;
    std::exit(3);
}

void contarAcao() {
    if (++acoes > LIMITE_DE_ACOES) {
        recusar("mais de " + std::to_string(LIMITE_DE_ACOES) + " ações: laço sem fim?");
    }
}

std::ostream &evento() {
    contarAcao();
    fecharLinhaDaSerial();
    return saida;
}

[[noreturn]] void encerrar(const char *motivo) {
    evento() << motivo << std::endl;
    std::exit(0);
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

// ---- arquivo de entrada ----

bool temMaisCampos(std::istringstream &campos) {
    campos >> std::ws;
    return !campos.eof();
}

long long campoInteiro(const std::string &texto, long long minimo, long long maximo,
                       const std::string &linha) {
    char *fim = nullptr;
    errno = 0;
    long long valor = std::strtoll(texto.c_str(), &fim, 10);
    if (texto.empty() || *fim != '\0' || errno != 0 || valor < minimo || valor > maximo) {
        recusar("valor '" + texto + "' fora de " + std::to_string(minimo) + " a " +
                std::to_string(maximo) + ": " + linha);
    }
    return valor;
}

long long proximoInteiro(std::istringstream &campos, long long minimo, long long maximo,
                         const std::string &linha) {
    std::string texto;
    if (!(campos >> texto)) {
        recusar("faltou um número: " + linha);
    }
    return campoInteiro(texto, minimo, maximo, linha);
}

// Lê os valores restantes da linha, pelo menos um.
void lerValores(std::istringstream &campos, std::deque<int> &destino, long long maximo,
                const std::string &linha) {
    if (!temMaisCampos(campos)) {
        recusar("faltaram os valores: " + linha);
    }
    while (temMaisCampos(campos)) {
        destino.push_back(static_cast<int>(proximoInteiro(campos, 0, maximo, linha)));
    }
}

void lerBytesDaSerial(std::istringstream &campos, const std::string &linha) {
    if (!temMaisCampos(campos)) {
        recusar("faltaram os bytes: " + linha);
    }
    for (std::string texto; campos >> texto;) {
        bytesDaSerial.push_back(texto == "-" ? NADA
                                             : static_cast<int>(campoInteiro(texto, 0, 255, linha)));
    }
}

void lerLinha(const std::string &linha) {
    std::istringstream campos(linha.substr(0, linha.find('#')));
    std::string nome;
    if (!(campos >> nome)) {
        return;
    }
    if (nome == "voltas") {
        voltas = static_cast<long>(proximoInteiro(campos, 0, 1000000, linha));
    } else if (nome == "relogio") {
        relogio = static_cast<uint32_t>(proximoInteiro(campos, 0, UINT32_MAX, linha));
        passoDoRelogio = static_cast<uint32_t>(proximoInteiro(campos, 0, UINT32_MAX, linha));
    } else if (nome == "digital") {
        int pino = static_cast<int>(proximoInteiro(campos, 0, A0 + CANAIS_ADC - 1, linha));
        lerValores(campos, entradas[pino], 1, linha);
    } else if (nome == "analogica") {
        int canal = static_cast<int>(proximoInteiro(campos, 0, CANAIS_ADC - 1, linha));
        lerValores(campos, entradas[A0 + canal], MAIOR_LEITURA_ADC, linha);
    } else if (nome == "serial") {
        lerBytesDaSerial(campos, linha);
    } else {
        recusar("entrada desconhecida: " + linha);
    }
    if (temMaisCampos(campos)) {
        recusar("sobrou texto na linha: " + linha);
    }
}

void lerArquivo(const char *caminho) {
    std::ifstream arquivo(caminho);
    if (!arquivo) {
        recusar(std::string("não abriu ") + caminho);
    }
    for (std::string linha; std::getline(arquivo, linha);) {
        lerLinha(linha);
    }
}

// ---- serial ----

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

template <typename T>
size_t escreverInteiro(T valor, int base) {
    if (base != DEC) {
        recusar("Serial.print só simula a base DEC");
    }
    return escreverTexto(std::to_string(valor));
}

// Pinos com PWM no Mega 2560.
bool temPwm(uint8_t pino) {
    return (pino >= 2 && pino <= 13) || (pino >= 44 && pino <= 46);
}

}  // namespace

// ---- pinos e tempo ----

void pinMode(uint8_t pino, uint8_t modo) {
    const char *nomes[] = {"INPUT", "OUTPUT", "INPUT_PULLUP"};
    if (modo > INPUT_PULLUP) {
        recusar("pinMode com modo desconhecido " + std::to_string(modo));
    }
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
    // Como no core do Mega, 0 a 15 são números de canal e valem o mesmo que A0 a A15.
    int fisico = pino < CANAIS_ADC ? A0 + pino : pino;
    if (fisico < A0 || fisico >= A0 + CANAIS_ADC) {
        recusar("analogRead no pino " + std::to_string(pino) + ", que não tem ADC");
    }
    int valor = lerEntrada(fisico, 0);
    evento() << "adc " << fisico << " " << valor << "\n";
    return valor;
}

void analogWrite(uint8_t pino, int valor) {
    if (!temPwm(pino)) {
        recusar("analogWrite no pino " + std::to_string(pino) + ", que não tem PWM no Mega");
    }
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

// ---- Serial ----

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
    contarAcao();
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

size_t SerialSimulada::print(const char texto[]) {
    return escreverTexto(texto);
}

size_t SerialSimulada::print(char caractere) {
    return write(static_cast<uint8_t>(caractere));
}

size_t SerialSimulada::print(unsigned char valor, int base) {
    return escreverInteiro(valor, base);
}

size_t SerialSimulada::print(int valor, int base) {
    return escreverInteiro(valor, base);
}

size_t SerialSimulada::print(unsigned int valor, int base) {
    return escreverInteiro(valor, base);
}

size_t SerialSimulada::print(long valor) {
    return escreverInteiro(valor, DEC);
}

size_t SerialSimulada::print(long valor, int base) {
    return escreverInteiro(valor, base);
}

size_t SerialSimulada::print(unsigned long valor) {
    return escreverInteiro(valor, DEC);
}

size_t SerialSimulada::print(unsigned long valor, int base) {
    return escreverInteiro(valor, base);
}

// Mesma conta de Print::printFloat do core AVR, em binary32 (lá, double também tem 32 bits): soma
// meia unidade da última casa e trunca. Por isso o resultado pode diferir do printf.
size_t SerialSimulada::print(double valor, int casas) {
    if (casas < 0) {
        recusar("Serial.print com número de casas negativo");
    }
    float numero = static_cast<float>(valor);
    if (std::isnan(numero)) {
        return escreverTexto("nan");
    }
    if (std::isinf(numero)) {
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
    texto += std::to_string(inteira);
    if (casas > 0) {
        texto += '.';  // como no core: sem casas, sem ponto
    }
    for (int i = 0; i < casas; i++) {
        resto *= 10.0f;
        int digito = static_cast<int>(resto);
        texto += static_cast<char>('0' + digito);
        resto -= static_cast<float>(digito);
    }
    return escreverTexto(texto);
}

int main(int argc, char **argv) {
#ifdef _WIN32
    // Sem isto, o fwrite também trocaria \n por \r\n.
    _setmode(_fileno(stdout), _O_BINARY);
#endif
    // Uma linha por vez: no Linux, se o verificador abortar ou o tempo acabar, os eventos anteriores
    // ficam na saída. (No Windows, _IOLBF vale como buffer cheio.)
    std::setvbuf(stdout, nullptr, _IOLBF, BUFSIZ);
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
