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
%3: canat = %1 + %2 ou I-RANGE @7:19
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

## Formas impressas

`%n` é um temporário criado pela tradução, numerado por rotina.

| Forma | Significado |
|---|---|
| `x: T = v` | declara `x` com um valor ou com o resultado de uma operação |
| `x := v`, `v[i] := x` | atribuição |
| `a + b ou I-RANGE @l:c` | operação verificada; sem `ou`, ela não tem como falhar |
| `converte v: T` | conversão explícita a partir do tipo `T` |
| `índice v de n ou V-INDEX @l:c` | confere `0 <= v < n` antes do acesso |
| `contagem v ou R-COUNT @l:c` | número de voltas do `vola_canat` |
| `copia v` | fotografa um valor que uma avaliação posterior pode mudar |
| `presença de v`, `conteúdo de v` | as duas metades de um `mapa_min` |
| `se c` / `senão` | decisão |
| `escopo` | bloco que limita a vida da variável do `vola_delia` |
| `laço Ln` / `corpo Ln` / `continua Ln` / `fim Ln` | as três partes de um laço |
| `sai de Ln se não c` | o teste do laço |
| `sai de Ln`, `continua em Ln` | `lanca` e `vola_minya` |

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

## Decisões

- **Constantes.** Uma expressão constante vira o valor já calculado. Uma constante citada pelo nome
  continua pelo nome, para o código gerado ficar legível. As de texto são a exceção: o valor entra
  direto no lugar do uso.
- **Cópias.** `copia` só aparece quando o operando é uma variável global e um operando seguinte chama
  uma função, porque só uma função pode mudar uma global no meio da expressão.
- **Falhas.** Uma operação sem falha possível não recebe código: conversão para faixa maior, inteiro para
  `duinë`, `-` em `duinë` e diferença entre instantes (modular, §22.4).
- **Sem otimizações.** O cálculo de constantes já vem da análise semântica. Nenhuma outra
  transformação é feita, então cada verificação da norma aparece na representação.
