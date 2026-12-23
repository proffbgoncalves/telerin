// Suporte de execução do código gerado pelo compilador Telerin (seções 22.3 a 22.7 do enunciado).
// Cada operação confere a faixa ANTES de produzir o resultado e, se não couber, chama tel_falha com
// a linha e a coluna do fonte .tel. Nada aqui depende de comportamento indefinido de C++ nem do
// tamanho de int, que no Mega tem 16 bits.
#ifndef TELERIN_RT_H
#define TELERIN_RT_H

#include <Arduino.h>
#include <math.h>
#include <stdint.h>

// ---- falha ----

enum tel_erro : uint8_t {
    TEL_I_RANGE,
    TEL_I_ZERO,
    TEL_F_RANGE,
    TEL_F_ZERO,
    TEL_B_SHIFT,
    TEL_T_RANGE,
    TEL_R_COUNT,
    TEL_V_INDEX
};

// Definida no .ino: saídas digitais em LOW e PWM em zero.
void tel_desligar_saidas();

// O .ino define TEL_USA_SERIAL quando o programa tem minya_lambë. Sem isso a Serial não entra no
// executável e a falha só desliga as saídas.
#ifdef TEL_USA_SERIAL
static bool tel_serial_ativa = false;

inline void tel_iniciar_serial(uint32_t taxa) {
    Serial.begin(taxa);
    tel_serial_ativa = true;
}

inline const __FlashStringHelper *tel_nome_do_erro(tel_erro erro) {
    switch (erro) {
        case TEL_I_RANGE: return F("I-RANGE");
        case TEL_I_ZERO: return F("I-ZERO");
        case TEL_F_RANGE: return F("F-RANGE");
        case TEL_F_ZERO: return F("F-ZERO");
        case TEL_B_SHIFT: return F("B-SHIFT");
        case TEL_T_RANGE: return F("T-RANGE");
        case TEL_R_COUNT: return F("R-COUNT");
        case TEL_V_INDEX: return F("V-INDEX");
    }
    return F("?");
}
#endif

// Primeira falha: desliga as saídas, emite "ERR código linha coluna" e para. Não reinicia.
__attribute__((noreturn, noinline)) inline void tel_falha(tel_erro erro, uint32_t linha, uint32_t coluna) {
    tel_desligar_saidas();
#ifdef TEL_USA_SERIAL
    if (tel_serial_ativa) {
        Serial.print(F("ERR "));
        Serial.print(tel_nome_do_erro(erro));
        Serial.write(uint8_t(' '));
        Serial.print((unsigned long)linha);
        Serial.write(uint8_t(' '));
        Serial.print((unsigned long)coluna);
        Serial.write(uint8_t(10));
    }
#else
    (void)erro;
    (void)linha;
    (void)coluna;
#endif
    for (;;) {
        yield();
    }
}

// ---- inteiros ----
// __builtin_*_overflow (GCC 5+; o core AVR traz o 7.3) calcula com precisão infinita e diz se o
// resultado coube em T. Vale para as três larguras, com e sem sinal, sem intermediário maior.

template <typename T>
inline T tel_soma(T a, T b, uint32_t linha, uint32_t coluna) {
    T r;
    if (__builtin_add_overflow(a, b, &r)) {
        tel_falha(TEL_I_RANGE, linha, coluna);
    }
    return r;
}

template <typename T>
inline T tel_subtrai(T a, T b, uint32_t linha, uint32_t coluna) {
    T r;
    if (__builtin_sub_overflow(a, b, &r)) {
        tel_falha(TEL_I_RANGE, linha, coluna);
    }
    return r;
}

template <typename T>
inline T tel_multiplica(T a, T b, uint32_t linha, uint32_t coluna) {
    T r;
    if (__builtin_mul_overflow(a, b, &r)) {
        tel_falha(TEL_I_RANGE, linha, coluna);
    }
    return r;
}

template <typename T>
inline T tel_nega(T a, uint32_t linha, uint32_t coluna) {
    return tel_subtrai<T>(T(0), a, linha, coluna);
}

// Divisor zero é I-ZERO. O menor valor com sinal por -1 não cabe: I-RANGE, na divisão e no resto.
template <typename T>
inline void tel_confere_divisao(T a, T b, uint32_t linha, uint32_t coluna) {
    if (b == T(0)) {
        tel_falha(TEL_I_ZERO, linha, coluna);
    }
    if (T(-1) < T(0) && b == T(-1)) {
        tel_nega<T>(a, linha, coluna);
    }
}

// C++11 também trunca em direção a zero, com o resto no sinal do dividendo.
template <typename T>
inline T tel_divide(T a, T b, uint32_t linha, uint32_t coluna) {
    tel_confere_divisao<T>(a, b, linha, coluna);
    return T(a / b);
}

template <typename T>
inline T tel_resto(T a, T b, uint32_t linha, uint32_t coluna) {
    tel_confere_divisao<T>(a, b, linha, coluna);
    return T(a % b);
}

// Inteiro para inteiro: confere o valor na faixa do destino, sem truncar bits.
template <typename Destino, typename Origem>
inline Destino tel_converte(Origem valor, uint32_t linha, uint32_t coluna) {
    Destino r;
    if (__builtin_add_overflow(valor, Origem(0), &r)) {
        tel_falha(TEL_I_RANGE, linha, coluna);
    }
    return r;
}

// ---- duinë (binary32) ----

inline float tel_finito(float valor, uint32_t linha, uint32_t coluna) {
    if (!isfinite(valor)) {
        tel_falha(TEL_F_RANGE, linha, coluna);
    }
    return valor;
}

inline float tel_soma_real(float a, float b, uint32_t linha, uint32_t coluna) {
    return tel_finito(a + b, linha, coluna);
}

inline float tel_subtrai_real(float a, float b, uint32_t linha, uint32_t coluna) {
    return tel_finito(a - b, linha, coluna);
}

inline float tel_multiplica_real(float a, float b, uint32_t linha, uint32_t coluna) {
    return tel_finito(a * b, linha, coluna);
}

// -0.0 == 0.0 em C++, então os dois zeros são F-ZERO, antes de olhar a faixa.
inline float tel_divide_real(float a, float b, uint32_t linha, uint32_t coluna) {
    if (b == 0.0f) {
        tel_falha(TEL_F_ZERO, linha, coluna);
    }
    return tel_finito(a / b, linha, coluna);
}

// Trunca em direção a zero e só então compara, com limites que são potências de 2 e portanto
// exatos em binary32 (2147483647 não é). NaN e infinito falham na comparação.
template <typename Destino>
inline Destino tel_real_para_inteiro(float valor, uint32_t linha, uint32_t coluna) {
    const bool com_sinal = Destino(-1) < Destino(0);
    const float potencia = sizeof(Destino) == 1 ? 256.0f : sizeof(Destino) == 2 ? 65536.0f : 4294967296.0f;
    const float limite = com_sinal ? potencia / 2.0f : potencia;
    const float menor = com_sinal ? -limite : 0.0f;
    const float inteiro = trunc(valor);
    if (!(inteiro >= menor && inteiro < limite)) {
        tel_falha(TEL_I_RANGE, linha, coluna);
    }
    return Destino(inteiro);
}

// ---- bits: T é uint8_t, uint16_t ou uint32_t; a quantidade é de qualquer tipo inteiro ----

template <typename T, typename Quantidade>
inline uint8_t tel_deslocamento(Quantidade k, uint32_t linha, uint32_t coluna) {
    if (k < Quantidade(0) || k >= Quantidade(sizeof(T) * 8)) {
        tel_falha(TEL_B_SHIFT, linha, coluna);
    }
    return uint8_t(k);
}

// Bit ligado que sai pela esquerda é I-RANGE: desfazer o deslocamento não devolve o valor.
template <typename T, typename Quantidade>
inline T tel_desloca_esquerda(T valor, Quantidade quantidade, uint32_t linha, uint32_t coluna) {
    const uint8_t k = tel_deslocamento<T, Quantidade>(quantidade, linha, coluna);
    const T r = T(uint32_t(valor) << k);
    if (T(uint32_t(r) >> k) != valor) {
        tel_falha(TEL_I_RANGE, linha, coluna);
    }
    return r;
}

template <typename T, typename Quantidade>
inline T tel_desloca_direita(T valor, Quantidade quantidade, uint32_t linha, uint32_t coluna) {
    return T(uint32_t(valor) >> tel_deslocamento<T, Quantidade>(quantidade, linha, coluna));
}

// ---- durações (uint32_t em milissegundos) ----

inline uint32_t tel_soma_duracao(uint32_t a, uint32_t b, uint32_t linha, uint32_t coluna) {
    uint32_t r;
    if (__builtin_add_overflow(a, b, &r)) {
        tel_falha(TEL_T_RANGE, linha, coluna);
    }
    return r;
}

inline uint32_t tel_subtrai_duracao(uint32_t a, uint32_t b, uint32_t linha, uint32_t coluna) {
    if (a < b) {
        tel_falha(TEL_T_RANGE, linha, coluna);
    }
    return a - b;
}

// Instantes: módulo 2^32, como millis(). Nunca falha.
inline uint32_t tel_diferenca_de_instantes(uint32_t fim, uint32_t inicio) {
    return fim - inicio;
}

// ---- repetição e vetores ----

template <typename T>
inline uint32_t tel_contagem(T vezes, uint32_t linha, uint32_t coluna) {
    if (vezes < T(0)) {
        tel_falha(TEL_R_COUNT, linha, coluna);
    }
    return uint32_t(vezes);
}

// Vetor com cópia por valor: em C++, um parâmetro T[] seria uma referência ao original.
template <typename T, uint16_t N>
struct tel_vetor {
    T v[N];
};

template <uint16_t N, typename Indice>
inline uint16_t tel_indice(Indice i, uint32_t linha, uint32_t coluna) {
    if (i < Indice(0) || uint32_t(i) >= N) {
        tel_falha(TEL_V_INDEX, linha, coluna);
    }
    return uint16_t(i);
}

// ---- serial ----

// O que 'mapa' devolve: presença e byte.
struct tel_opcional {
    bool presente;
    uint8_t valor;
};

#ifdef TEL_USA_SERIAL
// Uma única Serial.read(): sem byte, ela devolve -1.
inline tel_opcional tel_ler_serial() {
    const int lido = Serial.read();
    const tel_opcional r = {lido >= 0, uint8_t(lido >= 0 ? lido : 0)};
    return r;
}

// Sempre em decimal: canat_min<8> é uint8_t e não pode sair como caractere.
inline void tel_imprime_com_sinal(int32_t valor) {
    Serial.print((long)valor);
}

inline void tel_imprime_sem_sinal(uint32_t valor) {
    Serial.print((unsigned long)valor);
}

inline void tel_imprime_real(float valor) {
    Serial.print(valor, 2);
}

inline void tel_imprime_logico(bool valor) {
    Serial.print(valor ? F("né") : F("aba_né"));
}

inline void tel_imprime_nivel(uint8_t nivel) {
    Serial.print(nivel == HIGH ? F("duimë") : F("dammë"));
}

inline void tel_imprime_texto(const __FlashStringHelper *texto) {
    Serial.print(texto);
}

inline void tel_escreve_byte(uint8_t valor) {
    Serial.write(valor);
}

// pet_lanca: exatamente um LF, e não o CR LF de println.
inline void tel_quebra_linha() {
    Serial.write(uint8_t(10));
}
#endif

#endif
