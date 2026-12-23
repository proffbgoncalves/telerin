# Representação intermediária (Etapa 5)

Entre a AST e o Arduino C++ o compilador monta um `ProgramaRi` (pacote `br.edu.iff.telerin.ri`).
Nele os nomes já estão resolvidos, os tipos são exatos, as constantes estão calculadas e a ordem de
avaliação está escrita, um passo por linha. O gerador só precisa trocar cada passo por C++.

Para ver a representação de um programa válido:

```bash
java -jar target/telerin.jar --ri programa.tel
```

Há oito exemplos comentados em `testes/ri/`, cada um com a saída esperada, conferida pelo `MainTest`.

## Por que não gerar direto da AST

A norma (§22.1) exige que os operandos sejam avaliados uma vez, da esquerda para a direita. C++11 não
garante isso: em `g + muda()` o compilador pode chamar `muda` antes de ler `g`. A representação
resolve o problema separando cada operação numa instrução própria:

```
%1: canat = copia g
%2: canat = chama muda()
%3: canat = %1 + %2 ou I-RANGE @12:21
```

Cada operação que pode falhar carrega o código da falha e a posição do operador no fonte, que é o que
a linha `ERR código linha coluna` informa em execução.

## Peças

| Peça | O que é |
|---|---|
| `ProgramaRi` | recursos, globais, funções, `minya` e `vola`, na ordem do fonte |
| `Valor` | algo pronto para ler: `Imediato` (constante calculada) ou `Variavel` |
| `Operacao` | um cálculo sobre valores prontos; nunca contém outra operação |
| `Instrucao` | um passo do programa; `Decisao`, `Escopo` e `Laco` contêm listas de instruções |
| `Falha` | códigos possíveis e posição no fonte |

Duas variáveis são a mesma só se forem o mesmo objeto, porque blocos irmãos podem repetir um nome.

O controle de fluxo continua estruturado, sem rótulos soltos nem blocos básicos. O alvo é C++, que tem
`if` e `for`; desmontar o controle em saltos só obrigaria o gerador a remontá-lo.

## Por que três endereços e não a AST anotada

A §23.5 aceita as duas saídas. A AST anotada deixaria para o gerador três decisões que a norma
amarra: em que ordem avaliar, onde guardar um valor que uma chamada posterior pode mudar e onde
inserir cada verificação de execução. Na representação essas decisões já estão tomadas e aparecem no
texto impresso, então dá para conferir cada uma sem olhar o C++. O preço é um temporário por
operação, que o compilador C++ elimina.

## Formas impressas

`%n` é um temporário criado pela tradução. Temporários e laços são numerados dentro de cada rotina
(função, `minya` ou `vola`), a partir de 1. Os demais nomes são os do fonte.

| Forma | Significado |
|---|---|
| `x: T = v` | declara `x` com um valor ou com o resultado de uma operação |
| `x := v`, `v[i] := x` | atribuição |
| `a + b ou I-RANGE @l:c` | operação verificada: códigos possíveis, linha e coluna do operador; sem `ou`, ela não tem como falhar |
| `a == b`, `abá v`, `- v` | comparação, negação lógica e negativo |
| `converte v: T` | conversão explícita a partir do tipo `T`; o destino é o tipo de quem recebe |
| `þarma_min v, k` | operação sobre bits, com a palavra do fonte; a largura é a do tipo de quem recebe |
| `índice v de n ou V-INDEX @l:c` | confere `0 <= v < n` antes do acesso |
| `v[i]` | lê um elemento; `i` já foi conferido |
| `[a, b]` | lista vetorial, com os elementos já avaliados |
| `contagem v ou R-COUNT @l:c` | número de voltas do `vola_canat` |
| `copia v` | fotografa um valor que uma avaliação posterior pode mudar |
| `presença de v`, `conteúdo de v` | as duas metades de um `mapa_min` |
| `chama f(a, b)` | chamada com os argumentos já avaliados; sem `x: T =` na frente, o resultado é descartado |
| `lê digital r`, `lê analógica r`, `lê serial`, `lê relógio` | leituras de hardware (`mapa_duimë`, `mapa_duinë`, `mapa`, `lúmë_min`) |
| `digital r := v`, `pwm r := v` | escritas de hardware (`car_duimë`, `car_duinë`) |
| `imprime v: T`, `imprime linha v: T`, `escreve byte v` | `pet`, `pet_lanca` e `pet_min`, com o tipo que decide o formato |
| `espera v`, `serial inicia n` | `lúmë_dammë` e `minya_lambë` |
| `retorna`, `retorna v` | `auta` |
| `se c` / `senão` | decisão |
| `escopo` | bloco que limita a vida da variável do `vola_delia` |
| `laço Ln` / `corpo Ln` / `continua Ln` / `fim Ln` | as três partes de um laço: teste, corpo e atualização |
| `sai de Ln se não c` | o teste do laço |
| `sai de Ln`, `continua em Ln` | `lanca` e `vola_minya`, com o número do laço de destino |

## Exemplos de saída

Os trechos abaixo saem de `java -jar target/telerin.jar --ri` sobre os arquivos de `testes/ri/`.

**Expressão** (`05_ordem_de_avaliacao.tel`): em `g + muda()`, `g` é fotografado antes da chamada; em
`muda() + g`, não há o que fotografar; em `v[g] = muda()`, o índice é conferido antes da chamada.

```
%1: canat = copia g
%2: canat = chama muda()
%3: canat = %1 + %2 ou I-RANGE @12:21
antes: canat = %3
%4: canat = chama muda()
%5: canat = %4 + g ou I-RANGE @13:27
depois: canat = %5
%6: canat = índice g de 3 ou V-INDEX @14:5
%7: canat = chama muda()
v[%6] := %7
```

**Decisão** (`02_decisao.tel`): `divisor != 0 ye 10 / divisor > 3`. A divisão só existe dentro do
`se`, então não é feita quando `divisor` vale zero.

```
%1: né_lambë = divisor != 0
%2: né_lambë = %1
se %2
  %3: canat = 10 / divisor ou I-ZERO/I-RANGE @8:32
  %4: né_lambë = %3 > 3
  %2 := %4
se %2
  digital led := duimë
senão
  digital led := dammë
```

**Laço** (`06_lanca_e_vola_minya.tel`): `vola_delia` com `vola_minya`, um laço interno com `lanca` e
um `lanca` dentro de `car_heco`. Cada salto diz para qual laço vai.

```
escopo
  i: canat = 0
  laço L1
    %1: né_lambë = i < 9
    sai de L1 se não %1
  corpo L1
    %2: né_lambë = i == 2
    se %2
      continua em L1
    laço L2
      sai de L2 se não né
    corpo L2
      sai de L2
    continua L2
    fim L2
    %3: né_lambë = i == 5
    se %3
      sai de L1
  continua L1
    %4: canat = i + 1 ou I-RANGE @6:43
    i := %4
  fim L1
```

**Chamada** (`04_chamada.tel`): `somar(1, somar(2, 3))` e um procedimento como comando, com uma lista
como argumento.

```
%1: canat = chama somar(2, 3)
%2: canat = chama somar(1, %1)
total: canat = %2
%3: [canat; 2] = [total, 4]
chama acender(led, %3)
```

## Verificação (§23.5)

| O que a §23.5 pede | Onde se vê |
|---|---|
| a ordem de avaliação é preservada | `05_ordem_de_avaliacao` e `TradutorExpressoesTest`: cada operação é uma linha, na ordem em que a norma manda avaliar |
| destinos de `lanca` e `vola_minya` | `06_lanca_e_vola_minya`: os saltos levam o número do laço; `ImpressoraRiTest` imprime saltos para dois laços aninhados |
| seleção sem passagem entre casos | `07_selecao`: cada caso fica no `senão` do anterior, então o fim de um caso não entra no seguinte |
| posições das falhas | toda operação que pode falhar imprime `@linha:coluna` do operador ou do acesso |

## Tradução das construções

| Telerin | Representação |
|---|---|
| `a ye b` | `t = a`; se `t`, avalia `b` e faz `t := b`. Se `a` é falso, `b` nem é avaliado. |
| `a heco_ye b` | o mesmo, com `b` no ramo `senão` |
| `né_cava x han b` | lê `x` uma vez, testa a presença e só então cria `b` com o conteúdo |
| `car_heco` | o seletor é avaliado uma vez e comparado em `se` encadeados; não há queda entre casos |
| `vola_né c` | teste antes do corpo |
| `vola_delia (i; c; a)` | `escopo` com a inicialização, teste antes e atualização em `continua` |
| `vola_car ... vola_né c` | teste em `continua` |
| `vola_canat n` | a contagem é avaliada uma vez; um contador regressivo invisível controla as voltas |
| `lanca`, `vola_minya` | saltam para `fim Ln` ou `continua Ln` do laço mais interno, mesmo dentro de `car_heco` |
| `v[i] = x` | índice, verificação do índice, valor e só então a escrita |
| `v[i]` em expressão | índice avaliado uma vez num temporário, conferido com `índice` e só então lido |
| `f(a, b)`, `[a, b]` | argumentos e elementos da esquerda para a direita, cada um uma vez, antes da chamada ou da lista |

## Decisões

- **Constantes.** Uma expressão constante vira o valor já calculado. Uma constante citada pelo nome
  continua pelo nome, para o código gerado ficar legível. As de texto são a exceção: o valor entra
  direto no lugar do uso.
- **Cópias.** Tudo é passado por valor, então só uma função pode mudar uma variável no meio de uma
  expressão, e só se ela for global. Por isso `copia` só aparece para uma global lida antes de um
  operando que chama uma função. Locais, parâmetros e constantes nunca são copiados.
  - Uma global escalar é copiada diante de qualquer chamada posterior. A cópia custa pouco e dispensa
    saber o que a função faz.
  - Uma global vetorial só é copiada se a chamada posterior pode escrever nela, diretamente ou por meio
    das funções que chama. Copiar até 256 elementos pesa na memória do Mega. O tradutor (`Efeitos`)
    calcula, para cada função, as globais em que ela e as funções que ela chama escrevem. Como a
    recursão é proibida (§22.6), essa conta sempre termina.

    Exemplo, com `mexe` escrevendo em `vet[0]` e `muda` só em `g`: `usa(vet, mexe())` copia `vet`;
    `usa(vet, muda())` e `usa(outro, mexe())` não copiam nada.
- **Falhas.** Uma operação sem falha possível não recebe código: conversão para faixa maior, inteiro para
  `duinë`, `-` em `duinë` e diferença entre instantes (modular, §22.4). Cada operação traz só os códigos
  que ela pode produzir. Na divisão e no resto sem sinal resta `I-ZERO`; com sinal, `I-RANGE`
  continua possível, porque o menor valor dividido por -1 sai da faixa.
- **Sem otimizações.** O cálculo de constantes já vem da análise semântica. Nenhuma outra
  transformação é feita, então cada verificação da norma aparece na representação.
