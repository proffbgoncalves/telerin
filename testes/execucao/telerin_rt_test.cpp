// Testes de telerin_rt.h: valores de referência da seção 22.8, limites de cada largura e comparação
// com uma conta feita em 128 bits. Usa só as declarações do Arduino falso; aqui a serial guarda o
// texto e yield() (chamada por quem parou) vira exceção, para um teste seguir depois da falha.
#define TEL_USA_SERIAL
#include "telerin_rt.h"

#include <iostream>
#include <limits>
#include <string>
#include <vector>

namespace {

struct Parou {
};

int conferidos = 0;
int errados = 0;
int desligadas = 0;
std::string serial;
std::vector<int> aReceber;

void confere(const std::string &nome, bool certo) {
    conferidos++;
    if (!certo) {
        errados++;
        if (errados <= 20) {
            std::cout << "FALHOU: " << nome << "\n";
        }
    }
}

// O que a operação fez: o valor, ou o texto que tel_falha mandou para a serial.
template <typename Operacao>
std::string resultado(Operacao operacao) {
    serial.clear();
    desligadas = 0;
    try {
        return std::to_string(operacao());
    } catch (const Parou &) {
        return desligadas == 1 ? serial : "saídas não desligadas";
    }
}

std::string erro(const char *codigo) {
    return std::string("ERR ") + codigo + " 7 9\n";
}

template <typename Operacao>
void espera(const std::string &nome, const std::string &esperado, Operacao operacao) {
    const std::string obtido = resultado(operacao);
    confere(nome + ": esperado " + esperado + ", obtido " + obtido, obtido == esperado);
}

typedef __int128 Largo;

template <typename T>
std::string naFaixa(Largo valor, const char *codigo) {
    const bool cabe = valor >= Largo(std::numeric_limits<T>::min()) && valor <= Largo(std::numeric_limits<T>::max());
    return cabe ? std::to_string(static_cast<long long>(valor)) : erro(codigo);
}

// Todos os valores em 8 bits; nos outros, os limites e a vizinhança deles.
template <typename T>
std::vector<T> amostra() {
    std::vector<T> valores;
    if (sizeof(T) == 1) {
        for (int i = std::numeric_limits<T>::min(); i <= int(std::numeric_limits<T>::max()); i++) {
            valores.push_back(T(i));
        }
        return valores;
    }
    const T menor = std::numeric_limits<T>::min();
    const T maior = std::numeric_limits<T>::max();
    const T raiz = T(T(1) << (sizeof(T) * 4));
    for (T d = 0; d < 4; d++) {
        for (T v : {T(menor + d), T(maior - d), d, T(raiz - d), T(raiz + d), T(maior / 2 + d)}) {
            valores.push_back(v);
        }
        if (menor < T(0)) {
            valores.push_back(T(-1 - d));
        }
    }
    return valores;
}

template <typename T>
void testarInteiros(const std::string &tipo) {
    for (T a : amostra<T>()) {
        espera("nega " + tipo, naFaixa<T>(-Largo(a), "I-RANGE"), [&] { return tel_nega<T>(a, 7, 9); });
        for (T b : amostra<T>()) {
            const std::string caso = tipo + " " + std::to_string(a) + " " + std::to_string(b);
            espera("soma " + caso, naFaixa<T>(Largo(a) + b, "I-RANGE"), [&] { return tel_soma<T>(a, b, 7, 9); });
            espera("subtrai " + caso, naFaixa<T>(Largo(a) - b, "I-RANGE"), [&] { return tel_subtrai<T>(a, b, 7, 9); });
            espera("multiplica " + caso, naFaixa<T>(Largo(a) * b, "I-RANGE"),
                    [&] { return tel_multiplica<T>(a, b, 7, 9); });
            // o resto só falha onde a divisão falha
            const std::string quociente = b == 0 ? erro("I-ZERO") : naFaixa<T>(Largo(a) / b, "I-RANGE");
            espera("divide " + caso, quociente, [&] { return tel_divide<T>(a, b, 7, 9); });
            const std::string resto = quociente[0] == 'E' ? quociente : naFaixa<T>(Largo(a) % b, "I-RANGE");
            espera("resto " + caso, resto, [&] { return tel_resto<T>(a, b, 7, 9); });
        }
    }
}

template <typename Destino, typename Origem>
void testarConversao(const std::string &nome) {
    for (Origem v : amostra<Origem>()) {
        espera("converte " + nome + " " + std::to_string(v), naFaixa<Destino>(Largo(v), "I-RANGE"),
                [&] { return tel_converte<Destino, Origem>(v, 7, 9); });
    }
}

template <typename Origem>
void testarConversoesDe(const std::string &origem) {
    testarConversao<int8_t, Origem>(origem + " para i8");
    testarConversao<uint8_t, Origem>(origem + " para u8");
    testarConversao<int16_t, Origem>(origem + " para i16");
    testarConversao<uint16_t, Origem>(origem + " para u16");
    testarConversao<int32_t, Origem>(origem + " para i32");
    testarConversao<uint32_t, Origem>(origem + " para u32");
}

template <typename T, typename Quantidade>
void testarDeslocamentos(const std::string &tipo) {
    const int largura = sizeof(T) * 8;
    for (T a : amostra<T>()) {
        for (int k = std::numeric_limits<Quantidade>::min() < 0 ? -2 : 0; k < largura + 2; k++) {
            const std::string caso = tipo + " " + std::to_string(a) + " " + std::to_string(k);
            const bool valida = k >= 0 && k < largura;
            espera("esquerda " + caso, valida ? naFaixa<T>(Largo(a) << k, "I-RANGE") : erro("B-SHIFT"),
                    [&] { return tel_desloca_esquerda<T, Quantidade>(a, Quantidade(k), 7, 9); });
            espera("direita " + caso, valida ? naFaixa<T>(Largo(a) >> k, "I-RANGE") : erro("B-SHIFT"),
                    [&] { return tel_desloca_direita<T, Quantidade>(a, Quantidade(k), 7, 9); });
        }
    }
    const Quantidade enorme = std::numeric_limits<Quantidade>::max();
    espera("quantidade enorme " + tipo, erro("B-SHIFT"), [&] { return tel_desloca_direita<T, Quantidade>(1, enorme, 7, 9); });
}

// Truncar em double é exato para todo float; a referência compara nele.
template <typename Destino>
void testarRealParaInteiro(const std::string &tipo) {
    const float maior = std::numeric_limits<float>::max();
    std::vector<float> valores = {0.0f, -0.0f, 0.5f, -0.5f, -0.99f, 1.0f, -1.0f, 2.9f, -2.9f, maior, -maior,
            std::numeric_limits<float>::infinity(), std::numeric_limits<float>::quiet_NaN()};
    for (float limite : {127.0f, 128.0f, 129.0f, 255.0f, 256.0f, 32767.0f, 32768.0f, 32769.0f, 65535.0f, 65536.0f,
                 2147483648.0f, 4294967296.0f}) {
        for (float v : {limite, nextafterf(limite, 0.0f), nextafterf(limite, maior), limite + 0.5f, limite - 0.5f}) {
            valores.push_back(v);
            valores.push_back(-v);
        }
    }
    for (float v : valores) {
        const double inteiro = trunc(double(v));
        const bool cabe = inteiro >= double(std::numeric_limits<Destino>::min())
                && inteiro <= double(std::numeric_limits<Destino>::max());
        espera("real para " + tipo + " " + std::to_string(v),
                cabe ? std::to_string(static_cast<long long>(inteiro)) : erro("I-RANGE"),
                [&] { return tel_real_para_inteiro<Destino>(v, 7, 9); });
    }
}

void testarReais() {
    const float maior = std::numeric_limits<float>::max();
    espera("média", std::to_string(22.0f), [] { return tel_divide_real(tel_soma_real(21.5f, 22.5f, 7, 9), 2.0f, 7, 9); });
    espera("soma infinita", erro("F-RANGE"), [&] { return tel_soma_real(maior, maior, 7, 9); });
    espera("subtração infinita", erro("F-RANGE"), [&] { return tel_subtrai_real(-maior, maior, 7, 9); });
    espera("produto infinito", erro("F-RANGE"), [&] { return tel_multiplica_real(maior, 2.0f, 7, 9); });
    espera("quociente infinito", erro("F-RANGE"), [&] { return tel_divide_real(maior, 0.5f, 7, 9); });
    espera("divisão por 0.0", erro("F-ZERO"), [] { return tel_divide_real(1.0f, 0.0f, 7, 9); });
    espera("divisão por -0.0", erro("F-ZERO"), [] { return tel_divide_real(1.0f, -0.0f, 7, 9); });
    espera("0.0 / 0.0", erro("F-ZERO"), [] { return tel_divide_real(0.0f, 0.0f, 7, 9); });
    espera("underflow vira zero", std::to_string(0.0f), [] { return tel_multiplica_real(1e-38f, 1e-38f, 7, 9); });
    testarRealParaInteiro<int8_t>("i8");
    testarRealParaInteiro<uint8_t>("u8");
    testarRealParaInteiro<int16_t>("i16");
    testarRealParaInteiro<uint16_t>("u16");
    testarRealParaInteiro<int32_t>("i32");
    testarRealParaInteiro<uint32_t>("u32");
}

// Valores escritos no enunciado, na mão.
void testarReferenciasDoEnunciado() {
    espera("þarma_min<8>(128, 1)", erro("I-RANGE"), [] { return tel_desloca_esquerda<uint8_t, int32_t>(128, 1, 7, 9); });
    espera("forma_min<8>(128, 7)", "1", [] { return tel_desloca_direita<uint8_t, int32_t>(128, 7, 7, 9); });
    espera("forma_min<8>(1, 8)", erro("B-SHIFT"), [] { return tel_desloca_direita<uint8_t, int32_t>(1, 8, 7, 9); });
    espera("5 - 4294967290 = 11 ms", "11", [] { return tel_diferenca_de_instantes(5UL, 4294967290UL); });
    espera("canat_min(255.9)", "255", [] { return tel_real_para_inteiro<uint8_t>(255.9f, 7, 9); });
    espera("canat_min(256.0)", erro("I-RANGE"), [] { return tel_real_para_inteiro<uint8_t>(256.0f, 7, 9); });
    espera("canat(-2.9)", "-2", [] { return tel_real_para_inteiro<int32_t>(-2.9f, 7, 9); });
    espera("índice -1", erro("V-INDEX"), [] { return tel_indice<3, int32_t>(-1, 7, 9); });
    espera("índice 3", erro("V-INDEX"), [] { return tel_indice<3, int32_t>(3, 7, 9); });
    espera("índice 2", "2", [] { return tel_indice<3, int32_t>(2, 7, 9); });
    espera("índice 65536 não dá a volta", erro("V-INDEX"), [] { return tel_indice<3, uint32_t>(65536UL, 7, 9); });
    espera("índice 255 de 256", "255", [] { return tel_indice<256, uint8_t>(255, 7, 9); });
}

void testarDuracoesEContagem() {
    const uint32_t maior = 4294967295UL;
    espera("soma de durações", "4294967295", [&] { return tel_soma_duracao(maior - 1, 1, 7, 9); });
    espera("soma acima do limite", erro("T-RANGE"), [&] { return tel_soma_duracao(maior, 1, 7, 9); });
    espera("subtração até zero", "0", [] { return tel_subtrai_duracao(500, 500, 7, 9); });
    espera("subtração negativa", erro("T-RANGE"), [] { return tel_subtrai_duracao(499, 500, 7, 9); });
    espera("contagem negativa", erro("R-COUNT"), [] { return tel_contagem<int32_t>(-1, 7, 9); });
    espera("contagem zero", "0", [] { return tel_contagem<int8_t>(0, 7, 9); });
    espera("maior contagem", "4294967295", [&] { return tel_contagem<uint32_t>(maior, 7, 9); });
}

template <typename Acao>
void esperaSerial(const std::string &nome, const std::string &esperado, Acao acao) {
    serial.clear();
    acao();
    confere(nome + ": esperado " + esperado + ", obtido " + serial, serial == esperado);
}

void testarSerial() {
    aReceber = {-1, 0, 255};
    const tel_opcional nada = tel_ler_serial();
    const tel_opcional zero = tel_ler_serial();
    const tel_opcional maior = tel_ler_serial();
    confere("sem byte", !nada.presente);
    confere("byte zero é presença", zero.presente && zero.valor == 0);
    confere("byte 255", maior.presente && maior.valor == 255);
    esperaSerial("byte como número", "65", [] { tel_imprime_sem_sinal(uint8_t(65)); });
    esperaSerial("menor canat", "-2147483648", [] { tel_imprime_com_sinal(-2147483647L - 1); });
    esperaSerial("maior canat_min<32>", "4294967295", [] { tel_imprime_sem_sinal(4294967295UL); });
    esperaSerial("lógicos e níveis", "né aba_né duimë dammë", [] {
        tel_imprime_logico(true);
        tel_escreve_byte(32);
        tel_imprime_logico(false);
        tel_escreve_byte(32);
        tel_imprime_nivel(HIGH);
        tel_escreve_byte(32);
        tel_imprime_nivel(LOW);
    });
    esperaSerial("um LF, sem CR", "\n", [] { tel_quebra_linha(); });
}

// Antes de Serial.begin a falha só desliga as saídas.
void testarFalhaSemSerial() {
    confere("falha antes da serial não imprime", resultado([] { return tel_divide<int32_t>(1, 0, 7, 9); }).empty());
    confere("mas desliga as saídas", desligadas == 1);
}

}  // namespace

SerialSimulada Serial;

void SerialSimulada::begin(unsigned long) {
}

int SerialSimulada::read() {
    const int valor = aReceber.front();
    aReceber.erase(aReceber.begin());
    return valor;
}

size_t SerialSimulada::write(uint8_t valor) {
    serial += char(valor);
    return 1;
}

size_t SerialSimulada::print(const __FlashStringHelper *texto) {
    serial += reinterpret_cast<const char *>(texto);
    return 0;
}

size_t SerialSimulada::print(long valor) {
    serial += std::to_string(valor);
    return 0;
}

size_t SerialSimulada::print(unsigned long valor) {
    serial += std::to_string(valor);
    return 0;
}

size_t SerialSimulada::print(double, int) {
    return 0;
}

void tel_desligar_saidas() {
    desligadas++;
}

void yield() {
    throw Parou();
}

int main() {
    testarFalhaSemSerial();
    tel_iniciar_serial(9600);
    testarReferenciasDoEnunciado();
    testarInteiros<int8_t>("i8");
    testarInteiros<uint8_t>("u8");
    testarInteiros<int16_t>("i16");
    testarInteiros<uint16_t>("u16");
    testarInteiros<int32_t>("i32");
    testarInteiros<uint32_t>("u32");
    testarConversoesDe<int8_t>("i8");
    testarConversoesDe<uint8_t>("u8");
    testarConversoesDe<int16_t>("i16");
    testarConversoesDe<uint16_t>("u16");
    testarConversoesDe<int32_t>("i32");
    testarConversoesDe<uint32_t>("u32");
    testarDeslocamentos<uint8_t, int8_t>("u8 por i8");
    testarDeslocamentos<uint16_t, uint8_t>("u16 por u8");
    testarDeslocamentos<uint32_t, int32_t>("u32 por i32");
    testarDeslocamentos<uint8_t, uint32_t>("u8 por u32");
    testarReais();
    testarDuracoesEContagem();
    testarSerial();
    std::cout << (conferidos - errados) << " de " << conferidos << " verificações passaram\n";
    return errados == 0 ? 0 : 1;
}
