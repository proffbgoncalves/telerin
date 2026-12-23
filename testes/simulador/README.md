# Simulador de Arduino

Permite conferir no PC o que o código gerado faz, sem placa. `Arduino.h` declara as funções do core AVR que o gerador usa; `simulador.cpp` as implementa, registra cada ação em uma linha e chama `setup()` uma vez e `loop()` o número de voltas pedido.

```bash
sh testes/simulador/rodar.sh                                     # exemplos escritos à mão
sh testes/simulador/executar.sh programa.ino programa.entrada    # um .ino qualquer
```

Requer `g++`. O `.ino` é compilado com `-std=gnu++11 -Wall -Werror` e com o verificador de comportamento indefinido.

## Entradas

O arquivo `.entrada` é opcional. `#` começa um comentário.

| Linha | Significado | Sem a linha |
|---|---|---|
| `voltas 3` | quantas vezes `loop()` roda | 1 |
| `digital 2 1 0` | leituras do pino 2, em ordem; a última se repete | LOW |
| `analogica 0 512 1023` | leituras de A0, em ordem; a última se repete | 0 |
| `serial 65 - 66` | bytes que `Serial.read()` devolve; `-` é uma leitura sem byte | sem bytes |
| `relogio 4294967290 5` | valor inicial de `millis()` e quanto avança a cada leitura | 0 e 1 |

`delay(n)` não espera: soma `n` ao relógio.

## Eventos

| Linha | Ação |
|---|---|
| `modo 13 OUTPUT` | `pinMode` |
| `escreve 13 HIGH` | `digitalWrite` |
| `le 2 LOW` | `digitalRead` |
| `adc 54 512` | `analogRead`, com o pino físico (A0 é 54) |
| `pwm 9 128` | `analogWrite` |
| `espera 1000` | `delay` |
| `serial inicia 9600` | `Serial.begin` |
| `serial "Ola\n"` | bytes enviados, até o LF ou até outro evento; os não ASCII saem como `\xC3` |
| `recebe 65`, `recebe nada` | `Serial.read` |
| `volta 1` | começo de uma chamada de `loop()` |
| `fim` | terminaram as voltas |
| `parado` | o programa parou de vez (falha de execução) |

## Limitações

- No PC, `int` tem 32 bits e `double`, 64; no Mega, 16 e 32. Um erro que só aparece com `int` de 16 bits não é visto aqui: por isso o código gerado também deve ser compilado para `arduino:avr:mega`.
- Não há tempo real, interrupções, ruído, limite de memória nem tamanho do buffer da serial.
- `analogWrite` só registra o valor; a forma de onda não é simulada.
