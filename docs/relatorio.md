# Relatório do compilador Telerin

Trabalho Prático de Compiladores, Engenharia de Computação, IFF Campus Bom Jesus do Itabapoana.
Grupo no GitHub: `iagoli` e `igorsl12`.

O compilador lê um programa Telerin 1.0 (`.tel`) e gera Arduino C++ para o Mega 2560, ou informa o erro com arquivo, linha e coluna. Como instalar e executar está no `README.md`. O registro teste a teste (entrada, etapa, esperado e observado) está em `docs/entrega/resultados.md`.

## Percurso de um programa

```text
.tel → tokens → árvore do parser → AST → AST validada + símbolos → representação → .ino + telerin_rt.h
       Etapa 1   Etapa 2            Etapa 3  Etapa 4                 Etapa 5         Etapa 6
```

Cada fase só começa se a anterior terminou sem erro. Por isso um programa inválido é sempre rejeitado na fase certa e nunca chega ao gerador.

## Etapa 1: análise léxica

- **Entregue:** `TelerinLexer.g4`; modo `--tokens`, que imprime linha, coluna, token e texto; descrição dos testes em `testes/lexico/README.md`.
- **Identificadores:** começam com letra Unicode ou `_` e continuam com letras, marcas, dígitos ou `_`.
- **Literais:** inteiros em decimal, binário (`0b`) e hexadecimal (`0x`); reais com ponto ou expoente; strings com os escapes `\n \r \t \" \\`.
- **Espaços e comentários** (`//` e `/* */`) são descartados. Operadores e delimitadores são tokens fixos.
- **Decisões:**
  - A entrada é lida em UTF-8 estrito: bytes malformados são erro, não viram caracteres trocados.
  - Uma palavra reservada escrita com acentos decompostos (NFD) casa primeiro com `ID`; o lexer a compara em NFC e corrige o tipo. O texto das strings não é normalizado.
  - Numeral, string, comentário e caractere inválidos têm tokens de erro próprios. Assim a mensagem diz o que está errado, em vez de um erro genérico do ANTLR.

## Etapa 2: análise sintática

- **Entregue:** `TelerinParser.g4`, separado do lexer; árvore com `--sintatico` (indentada) e `--lisp` (uma linha); imagens em `testes/sintatico/arvores/`; precedência explicada no `README.md`.
- **Decisões:**
  - Há uma regra por nível de precedência. `a < b < c` é erro sintático, porque a regra relacional aceita no máximo um operador.
  - A análise para no primeiro erro sintático: os seguintes costumam ser consequência dele.
  - `EstrategiaErros` escreve as mensagens em português.
  - Erros de significado passam pelo parser de propósito (`testes/sintatico/semanticos/`).

## Etapa 3: árvore sintática abstrata

- **Entregue:** nós em `ast/`, descritos em `docs/ast_nos.md`; `ConstrutorAst`; modo `--ast`. A diferença entre as duas árvores está no `README.md`.
- **Decisões:**
  - Os nós são `record`s imutáveis em interfaces seladas. Se um nó novo for criado, o `switch` que o esquecer não compila.
  - Cada nó guarda linha e coluna; as operações guardam também a posição do operador, usada nas falhas de execução.

## Etapa 4: análise semântica

- **Entregue:** pacote `semantica/`; tabela de símbolos com `--simbolos`; relação das regras, com seção, mensagem e teste de cada uma, em `docs/regras_semanticas.md`.
- **Decisões:**
  - São quatro passadas: nomes, tipos, fluxo e recursos. As assinaturas são coletadas antes dos corpos, então uma função pode ser usada antes de ser declarada.
  - Os erros são ordenados por linha e coluna.
  - O que depende de valores conhecidos é rejeitado na compilação; o resto vira verificação de execução. A divisão está em `docs/regras_semanticas.md`, "Compilação e execução".

## Etapa 5: representação para geração de código

- **Entregue:** pacote `ri/`; modo `--ri`; formato e exemplos em `docs/representacao.md`.
- **Decisão:** instruções de três endereços com controle estruturado. C++ não garante a ordem de avaliação dentro de uma expressão e Telerin exige da esquerda para a direita; com um passo por linha, a ordem fica escrita. A alternativa, a AST anotada, deixaria essa decisão para o gerador.

## Etapa 6: geração de Arduino C++

- **Entregue:** pacote `geracao/`; `telerin_rt.h`; três pares `.tel`/`.ino` em `testes/geracao/`; mapeamento em `docs/geracao_cpp.md`.
- **Decisões:**
  - Só tipos de largura fixa: `int` tem 16 bits no Mega.
  - A faixa é conferida antes de a operação produzir o resultado.
  - `car_heco` vira `if`/`else`: não há passagem entre casos e `break` pertence sempre ao laço.
  - O `.ino` anterior é apagado antes de o `.tel` ser lido.

## Etapa 7: integração e validação

A ferramenta única é `java -jar target/telerin.jar --saida <pasta> <arquivo.tel>`. O código de saída é 0 sem erros, 1 em erro e 2 em uso incorreto.

### Versões

| Item | Versão |
|---|---|
| JDK | 21.0.13 |
| ANTLR, gerador e runtime | 4.13.2 |
| JUnit | 5.11.0 |
| g++ (testes no PC) | 13.3.0 |
| arduino-cli | 1.6.1 |
| Core `arduino:avr` | 1.8.8 |
| avr-gcc | 7.3.0 |

### Compilação para o Mega

`arduino-cli compile -b arduino:avr:mega`. A saída de cada compilação está em `docs/entrega/compilacao/`.

| Programa | Flash (de 253952 bytes) | RAM global (de 8192 bytes) |
|---|---|---|
| `01_calculos_e_serial` | 2292 | 185 |
| `02_lacos_e_selecao` | 3164 | 205 |
| `03_botao_adc_e_pwm` | 3868 | 201 |

A RAM informada é só a das variáveis globais; a pilha usada em execução não entra na conta.

### Comportamento dos três programas

O grupo não testou em placa. Como permite a §23.7, o código gerado é compilado no PC contra um Arduino simulado, e a lista de eventos é comparada com a escrita à mão no `.esperado`.

| Programa | Entrada simulada | Esperado | Observado |
|---|---|---|---|
| `01_calculos_e_serial` | nenhuma | `22.00` e um LF na serial | igual |
| `02_lacos_e_selecao` | duas voltas de `loop` | a cada volta: `1`, `3`, LED em HIGH, `0`, `Ola`, `Ola`, espera de 1000 ms | igual |
| `03_botao_adc_e_pwm` | botão LOW, HIGH, LOW; ADC 1023, 1023, 514; byte 65 na 2ª volta | PWM 255, 0, 128; `A` devolvido na 2ª volta | igual |

Os paralelos em C++ do enunciado (§6.1.4, §19.2 e §25.2), escritos à mão, produzem os mesmos eventos dos programas gerados.

**Recursos simulados:** pinos digitais, ADC, PWM (só o valor), serial e relógio.

## Requisitos mínimos (§24) e testes

Os números são da última execução registrada em `docs/entrega/resultados.md`.

| Requisito | Onde é testado | Resultado |
|---|---|---|
| 1. Tokens e sintaxe, com precedência | `testes/lexico/`; `testes/sintatico/`; `testes/ast/01_precedencia` | léxico 16 de 16; sintático 120 de 120 |
| 2. Inspecionar a árvore do parser e a AST | `--sintatico`, `--lisp`, `--ast`; `testes/sintatico/arvores/`; `testes/ast/` | AST 3 de 3 |
| 3. Tabela de símbolos e verificações semânticas | `testes/semantico/`; `docs/regras_semanticas.md` | 54 de 54 |
| 4. Erros localizados e nenhum código para entrada inválida | os três `invalidos/`, com um `.ino` antigo na pasta de saída | 115 de 115 |
| 5. Arduino C++ que preserva as regras e as verificações | `testes/ri/`; `testes/geracao/`; `testes/geracao/falhas/`; `testes/execucao/` | representação 8 de 8; comportamento 10 de 10; falhas 17 de 17; `telerin_rt.h` 687968 de 687968 |
| 6. Compilação para o Mega e validação | `docs/entrega/compilacao/`; seção anterior | 3 de 3 |
| 7. Testes e evidências de cada etapa | `docs/entrega/resultados.md` | falta o ANTLR Lab (ver limitações) |
| 8. Fontes e instruções reproduzíveis | `README.md`; `testes/entrega/empacotar.sh` | pacote construído e testado em uma pasta vazia |

`mvn clean package` roda ainda 952 testes JUnit sobre as partes internas.

## Limitações

- **Placa:** nada foi executado em um Mega real. Tempo real, ruído elétrico, forma de onda do PWM, buffer da serial e uso de pilha não foram verificados.
- **Simulador:** no PC, `int` e `double` são maiores que no Mega. O código gerado usa tipos de largura fixa por isso, mas um erro que dependa do `avr-gcc` só apareceria na placa.
- **ANTLR Lab:** as capturas pedidas na §23.2 ainda não estão no repositório. As imagens em `testes/sintatico/arvores/` são do `TreeViewer` do ANTLR 4.13.2.
- **Erros por execução:** a análise sintática informa só o primeiro erro; a semântica informa todos os que encontrar.

## Roteiro da apresentação

Um programa válido por todas as etapas:

```bash
P=testes/geracao/02_lacos_e_selecao.tel
java -jar target/telerin.jar --tokens $P      # Etapa 1
java -jar target/telerin.jar --sintatico $P   # Etapa 2
java -jar target/telerin.jar --ast $P         # Etapa 3
java -jar target/telerin.jar --simbolos $P    # Etapa 4
java -jar target/telerin.jar --ri $P          # Etapa 5
java -jar target/telerin.jar --saida saida $P # Etapa 6
arduino-cli compile -b arduino:avr:mega saida/02_lacos_e_selecao   # Etapa 7
```

Três inválidos, cada um rejeitado na sua etapa e sem deixar `.ino`:

```bash
java -jar target/telerin.jar --saida saida testes/lexico/invalidos/01_binario_invalido.tel
java -jar target/telerin.jar --saida saida testes/sintatico/invalidos/07_comparacao_encadeada.tel
java -jar target/telerin.jar --saida saida testes/semantico/invalidos/e03_reatribui_constante.tel
```

Uma falha que só aparece em execução: `testes/geracao/falhas/v_index.tel` termina com `ERR V-INDEX 7 5` e as saídas desligadas.

O histórico do Git e as issues mostram quem implementou cada parte. Cada integrante apresenta a sua.
