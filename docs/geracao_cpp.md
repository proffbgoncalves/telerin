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

`setup()` roda uma vez e `loop()` é chamada de novo pelo core enquanto a placa estiver ligada, como `minya` e `vola`. Um `minya` ou `vola` vazio gera a função vazia, que o core exige.

## Funções

| Telerin | C++ |
|---|---|
| `car T nome(...)` | função `T nome(...)`, com o tipo C++ da tabela abaixo |
| `car aba_car nome(...)` | função `void` |
| `auta expr` | `return`, depois de calcular `expr` nos temporários |
| parâmetro | por valor: um vetor chega copiado, porque `tel_vetor` é uma `struct` |
| parâmetro recurso (`leper_car`, `duinë_car`...) | `uint8_t` com o número do pino; não cria outro recurso |
| `ela chamada(...)` | a chamada como comando, com os argumentos calculados da esquerda para a direita |

Uma falha dentro da função para o programa inteiro, como em qualquer outro ponto (`falhas/dentro_de_funcao`).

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

Cada código tem um programa em `testes/geracao/falhas/`; o esperado de cada um termina com as saídas desligadas, uma única linha `ERR` (se houver serial) e `parado`, sem nenhum evento depois.

| Código | Programa | Outras variações |
|---|---|---|
| `I-RANGE` | `i_range` (soma) | `i_range_conversao`, `i_range_de_duine`, `i_range_deslocamento`, `i_range_menor_por_menos_um`, `i_range_produto_16_bits`, `i_range_subtracao_sem_sinal` |
| `I-ZERO` | `i_zero` (resto) | `dentro_de_funcao` (divisão numa função chamada num laço) |
| `F-RANGE` | `f_range` | |
| `F-ZERO` | `f_zero` | |
| `B-SHIFT` | `b_shift` | |
| `T-RANGE` | `t_range` | |
| `R-COUNT` | `r_count` | |
| `V-INDEX` | `v_index` (escrita) | `v_index_negativo` (leitura) |
| sem `ERR` | `sem_serial` (programa sem `minya_lambë`) | |

Num programa válido com `minya_lambë`, nenhuma falha acontece antes de a serial ser iniciada: `minya_lambë` é o primeiro item de `minya` (§10.2), o valor inicial de uma global é constante e o `lúmë<lúmë_min>` adiado só é atribuído depois de `minya_lambë` (§22.2). Por isso não há teste de falha com serial declarada e ainda parada; a conferência de `tel_serial_ativa` em `tel_falha` é só uma proteção a mais.

## Como foi conferido

`sh testes/geracao/rodar.sh` gera cada programa, compila com `g++` e compara pinos, serial e esperas com o resultado escrito à mão. Pinos, ADC, PWM, serial e relógio são simulados (`testes/simulador/README.md`). No Linux ou no WSL, a compilação usa o verificador de comportamento indefinido; no Windows, o `g++` do MinGW não o tem, e o script avisa.

Os paralelos C++ do próprio enunciado (§6.1.4 e §25.2) e o C++ descrito em §19.2, escritos à mão em `testes/simulador/exemplos/enunciado_*.ino`, produzem no simulador os mesmos eventos dos três pares gerados: o `.esperado` dos pares não depende só do que o compilador faz.

Na primeira versão do script, os 52 programas que ele tinha também foram compilados para `arduino:avr:mega`, sem aviso no código gerado, e os de `testes/geracao/` rodaram no emulador simavr, de onde só se conferiu a saída serial. Ela foi igual à esperada em 24 dos 27; em `04`, `05` e `10` diferem as linhas que dependem do relógio ou das entradas roteirizadas, que o simavr não recebe.

Limitações: nada foi executado em uma placa real, e tempo real, ruído elétrico e a forma de onda do PWM não foram verificados.
