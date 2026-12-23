# Geração de Arduino C++ (Etapa 6)

O gerador (pacote `br.edu.iff.telerin.geracao`) percorre a representação de `docs/representacao.md` e grava, em `<saída>/<nome>/`, o `<nome>.ino` e o `telerin_rt.h`. O primeiro é o programa; o segundo, igual para todos, traz as operações verificadas.

## Exemplos

Três pares comentados, com o `.ino` guardado ao lado do `.tel`. O `rodar.sh` falha se o arquivo guardado deixar de ser o que o compilador gera.

| Par em `testes/geracao/` | Cobre | Flash | RAM global |
|---|---|---|---|
| `01_calculos_e_serial` | `duinë`, função e serial | 2292 bytes | 185 bytes |
| `02_lacos_e_selecao` | os quatro laços, seleção e vetor (programa da §25) | 3164 bytes | 205 bytes |
| `03_botao_adc_e_pwm` | botão, ADC, PWM e byte opcional (§19.2) | 3868 bytes | 201 bytes |

Memória informada por `arduino-cli compile -b arduino:avr:mega`, de 253952 bytes de flash e 8192 de RAM. Versões: arduino-cli 1.6.1, core `arduino:avr` 1.8.8, avr-gcc 7.3.0, JDK 21.0.13.

## Organização

| Telerin | C++ |
|---|---|
| `hauda` | constantes com o número do pino, mais a configuração no início de `setup()` |
| globais | globais, na ordem do fonte |
| `car` | protótipos primeiro, depois as funções: em Telerin a ordem não importa |
| `minya` | `setup()`, depois da configuração dos pinos |
| `vola` | `loop()` |

## Tipos

| Telerin | C++ |
|---|---|
| `canat`, `canat<8/16/32>` | `int32_t`, `int8_t`/`int16_t`/`int32_t` |
| `canat_min`, `canat_min<8/16/32>` | `uint8_t`, `uint8_t`/`uint16_t`/`uint32_t` |
| `duinë` | `float` |
| `né_lambë` | `bool` |
| `duimë_dammë` | `uint8_t`, com `HIGH` ou `LOW` |
| `lúmë`, `lúmë<lúmë_min>` | `uint32_t`, em milissegundos |
| `lambë` | texto na flash, `F("...")` |
| `mapa_min` | `tel_opcional` (`presente` e `valor`) |
| `[T; n]` | `tel_vetor<T, n>`, uma `struct`: atribuir, passar e retornar copiam os elementos |
| recurso | `uint8_t`, o número do pino |

Nunca se usa `int`, que no Mega tem 16 bits.

## Recursos

| Declaração | `setup()` | Uso |
|---|---|---|
| saída digital `leper_car` | `digitalWrite` com o valor inicial, depois `pinMode(OUTPUT)` | `digitalWrite` |
| saída PWM `duinë_car` | `digitalWrite(LOW)`, `pinMode(OUTPUT)`, `analogWrite` inicial | `analogWrite` |
| entrada com pull-up `leper_duimë` | `pinMode(INPUT_PULLUP)` | `digitalRead` |
| as demais entradas | `pinMode(INPUT)` | `digitalRead` ou `analogRead` |

O nível é escolhido antes de o pino virar saída, para ele não passar pelo nível oposto.

## Expressões e comandos

Cada passo da representação vira um comando C++, com o resultado em um temporário `tel_t<n>`. Nenhuma expressão C++ tem dois efeitos, então a ordem de avaliação de C++ não interfere.

| Telerin | C++ |
|---|---|
| `a + b` | `tel_soma<T>(a, b, linha, coluna)`; o mesmo vale para as outras operações que podem falhar |
| `ye`, `heco_ye` | `if`: o segundo operando só é calculado quando necessário |
| `v[i]` | `tel_indice<n, T>(i, linha, coluna)` e depois `v.v[...]` |
| os quatro laços | `for (;;)` com o teste no início ou no fim |
| `lanca` | `break` |
| `vola_minya` | `continue`, ou `goto tel_continua<n>` quando há atualização ou teste a fazer antes da próxima volta |
| `car_heco` | `if`/`else` encadeados: não há passagem automática entre casos e `break` é sempre do laço |

## Nomes

Os nomes perdem os acentos (`lúz` vira `luz`; `þ` vira `th`). Se dois ficarem iguais, ou se o nome já existir em C++ ou no core Arduino, recebe `_1`, `_2`... O prefixo `tel_` é do compilador.

## Falhas em execução

A operação confere a faixa **antes** de produzir o resultado. Na primeira falha, `tel_falha`:

1. chama `tel_desligar_saidas()`: saídas digitais em LOW, PWM em 0;
2. se `minya_lambë` já foi executado, envia `ERR código linha coluna` e LF, com a posição no `.tel`;
3. para em um laço infinito.

Os oito códigos têm testes em `testes/geracao/falhas/`.

## Como foi conferido

`sh testes/geracao/rodar.sh` gera cada programa, compila com `g++` e compara pinos, serial e esperas com o resultado escrito à mão. Pinos, ADC, PWM, serial e relógio são simulados (`testes/simulador/README.md`).

Os 52 programas do script também foram compilados para `arduino:avr:mega`, sem aviso no código gerado, e os de `testes/geracao/` rodaram no emulador simavr, de onde só se conferiu a saída serial. Ela foi igual à esperada em 24 dos 27; em `04`, `05` e `10` diferem as linhas que dependem do relógio ou das entradas roteirizadas, que o simavr não recebe.

Limitações: nada foi executado em uma placa real, e tempo real, ruído elétrico e a forma de onda do PWM não foram verificados.
