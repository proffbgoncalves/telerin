# Simulador de Arduino

Permite conferir no PC o que o código gerado faz, sem placa. `Arduino.h` declara as funções do core AVR que o gerador usa, com as mesmas assinaturas; `simulador.cpp` as implementa, registra cada ação em uma linha e chama `setup()` uma vez e `loop()` o número de voltas pedido.

```bash
sh testes/simulador/rodar.sh                                     # exemplos escritos à mão
sh testes/simulador/executar.sh programa.ino programa.entrada    # um .ino qualquer
```

Requer `g++` e `timeout`. O `.ino` é compilado com `-std=gnu++11 -Wall -Werror` e, quando o `g++` permite, com o verificador de comportamento indefinido (`-fsanitize=undefined -fno-sanitize-recover=all`): um estouro ou deslocamento inválido em C++ para o teste em vez de dar um valor qualquer.

`rodar.sh` executa cada `exemplos/*.ino` e compara os eventos com o `.esperado` usando `diff`. Para provar que a comparação acusa diferenças, compara a mesma saída também com o `.esperado` sem o último evento e com o primeiro evento levado para o fim; se alguma dessas passar, o teste falha.

| Exemplo | Escrito à mão a partir de | Usa |
|---|---|---|
| `botao` | — | `digitalRead` com pull-up, `digitalWrite`, serial |
| `relogio` | — | ADC, PWM, `Serial.read` com e sem byte, byte fora do ASCII, `millis` com espera ativa perto de dar a volta em 2³², `print` de real e inteiro, três voltas |
| `enunciado_6_1_4` | paralelo C++ da seção 6.1.4 | o mesmo resultado do par `testes/geracao/01` |
| `enunciado_25_2` | paralelo C++ da seção 25.2 | o mesmo resultado do par `testes/geracao/02` |
| `enunciado_19_2` | texto da seção 19.2 (o enunciado não traz a listagem) | o mesmo resultado do par `testes/geracao/03` |

## Windows e WSL

| Ambiente | Verificador | Observação |
|---|---|---|
| Linux, ou Ubuntu no WSL (`g++` 13) | sim | — |
| Windows, Git Bash com o `g++` do MinGW (Strawberry) | não: falta a `libubsan` | o executável é ligado com `-static`, porque o Git Bash põe no `PATH` outra `libstdc++-6.dll` |

`ubsan.sh` compila e liga um programa vazio com o verificador. Se não der, avisa uma vez, na saída de erro, que o comportamento indefinido **não** está sendo verificado, e o resultado final dos `rodar.sh` diz `SEM -fsanitize=undefined`. Variáveis:

| Variável | Valores | Padrão |
|---|---|---|
| `TEL_UBSAN` | `sim` ou `nao`: pula o teste do `g++` | testa |
| `TEL_TEMPO_LIMITE` | segundos que o programa pode rodar | 10 |

Código de saída de `executar.sh`: 0 terminou; 1 o verificador de comportamento indefinido parou o programa (a mensagem dele sai na saída de erro); 2 uso errado; 3 o simulador recusou (veja abaixo); 4 não compilou; 124 passou do tempo limite; outro, o programa abortou de outro jeito. A saída padrão tem buffer de linha, então no Linux os eventos anteriores a um aborto ou ao tempo limite aparecem.

## Entradas

O arquivo `.entrada` é opcional. `#` começa um comentário. Um valor fora da faixa, uma linha desconhecida ou texto sobrando na linha fazem o simulador recusar o teste.

| Linha | Significado | Faixa | Sem a linha |
|---|---|---|---|
| `voltas 3` | quantas vezes `loop()` roda | 0 a 1000000 | 1 |
| `digital 2 1 0` | leituras do pino 2, em ordem; a última se repete | pinos 0 a 69, valores 0 e 1 | LOW |
| `analogica 0 512 1023` | leituras de A0, em ordem; a última se repete | canais 0 a 15, valores 0 a 1023 | 0 |
| `serial 65 - 66` | bytes que `Serial.read()` devolve; `-` é uma leitura sem byte | 0 a 255 | sem bytes |
| `relogio 4294967290 5` | valor inicial de `millis()` e quanto avança a cada leitura | 0 a 2³²−1 | 0 e 1 |

`millis()` é virtual: começa no valor pedido, avança a cada leitura (para que uma espera ativa termine) e dá a volta em 2³², como no Mega. `delay(n)` não espera: soma `n` ao relógio.

## Eventos

| Linha | Ação |
|---|---|
| `modo 13 OUTPUT` | `pinMode` |
| `escreve 13 HIGH` | `digitalWrite` |
| `le 2 LOW` | `digitalRead` |
| `adc 54 512` | `analogRead`, com o pino físico (A0 é 54; como no core, `analogRead(0)` é A0) |
| `pwm 9 128` | `analogWrite` |
| `espera 1000` | `delay` |
| `serial inicia 9600` | `Serial.begin` |
| `serial "Ola\n"` | bytes enviados, até o LF ou até outro evento; os não ASCII saem como `\xC3` |
| `recebe 65`, `recebe nada` | `Serial.read` |
| `volta 1` | começo de uma chamada de `loop()` |
| `fim` | terminaram as voltas |
| `parado` | o programa parou de vez (falha de execução: o laço de parada chama `yield()`) |

O simulador recusa (código 3, motivo na saída de erro) o uso da serial antes de `Serial.begin`, `pinMode` com modo desconhecido, `analogRead` em pino sem ADC, `analogWrite` em pino sem PWM no Mega (só 2 a 13 e 44 a 46), `Serial.print` em base diferente de `DEC` e mais de um milhão de eventos e bytes enviados, que quase sempre é um laço sem fim.

## Limitações

- No PC, `int` tem 32 bits e `double`, 64; no Mega, 16 e 32. `long` tem 64 bits no Linux e 32 no Windows e no Mega. Um erro que só aparece com `int` de 16 bits não é visto aqui: por isso o código gerado usa só tipos de largura fixa (`int32_t`, `uint8_t`...) e também deve ser compilado para `arduino:avr:mega`. Um `.ino` escrito à mão que guarde `millis()` em `unsigned long` não dá a volta em 2³² no Linux; o exemplo `relogio` usa `uint32_t` por isso.
- `Serial.print(real, casas)` repete a conta do core AVR em `float`, mas a aritmética do resto do programa usa a do PC.
- No Windows o verificador de comportamento indefinido não roda; para a prova completa, use Linux ou WSL.
- Não há tempo real, interrupções, ruído, limite de memória nem tamanho do buffer da serial.
- `analogWrite` só registra o valor; a forma de onda não é simulada.
- Nenhum pino é conferido contra o modo: ler uma saída ou escrever numa entrada só aparece no registro.
