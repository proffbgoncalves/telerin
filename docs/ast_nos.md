# AST: de cada regra da gramática ao nó

Pacote `br.edu.iff.telerin.ast`. A AST guarda o que foi escrito, inclusive o que é inválido
(largura 7, vetor de tamanho 0, 256 em `canat_min`): quem rejeita é a semântica. Não importa
nada de `org.antlr`.

## Convenções para quem constrói a AST

- **Posição de um nó** = primeiro token que ele cobre (`ctx.getStart()`), linha e coluna **a partir
  de 1**. O ANTLR conta a coluna a partir de 0: some 1 (como o `ColetorErros`). `Posicao` recusa 0.
- **Inteiros fora de expressão** (largura, tamanho de vetor, pino, taxa serial, numerador e
  denominador) viram `Inteiro(posicao, lexema)`: o lexema fica intacto, sem `int`.
- **Nome declarado** é `Identificador` (posição do nome, não do tipo); **nome usado** é `Nome`.
  Os dois guardam o texto em **NFC** (dois nomes iguais após NFC são o mesmo nome, 5.1); a
  posição continua a do texto original. Passe o lexema como veio, sem normalizar.
- **Informação por nó** (tipos, vínculos) vai em `IdentityHashMap`. Os records comparam por
  conteúdo e dois nós iguais podem ser pontos diferentes do programa; `HashMap` e `HashSet`
  fundem esses nós em silêncio. A profundidade da AST também é limitada pela pilha (`hashCode`,
  `equals` e `toString` são recursivos).
- **Opcional** é `Optional`; **listas** são copiadas e imutáveis (`List.copyOf`).
- Parênteses não geram nó. A precedência já está na forma da árvore.
- Os nós validam o que a gramática garante (aridade de `OperacaoBits`, recurso em `Leitura`,
  tipo numérico em `Conversao`...). Se o construtor lançar exceção, o erro é do construtor.

## Mapa

| Regra do parser | Nó | Observação |
|---|---|---|
| `programa` | `Programa(recursos, globais, funcoes, minya, vola)` | posição: `hauda` |
| `blocoHauda` / `declaracaoRecurso` | `Recurso(tipo, nome, pino, valorInicial?)` | o valor depois de `:` é opcional |
| `pino` | `Pino(tipo{DIGITAL, ANALOGICO}, numero)` | |
| `declaracaoGlobal` (variável) | `Variavel(tipo, nome, inicializador?)` | sem `= ...` → `Optional.empty()` |
| `declaracaoLocal` (variável) | `Variavel(...)` | sempre com inicializador |
| `declaracaoConstante` | `Constante(tipo, nome, valor)` | posição: `glanna` |
| `tipoSimples` | `TipoSimples(base, largura?)` | `base` = `TipoSimples.Base`; `lúmë<lúmë_min>` é `INSTANTE`; os 5 `tipoRecurso` também são `Base` |
| `tipoVetor` | `TipoVetor(elemento, tamanho)` | `[tipoSimples ; n]` |
| `funcao` | `Funcao(retorno, nome, parametros, corpo)` | retorno `aba_car` = procedimento |
| `parametro` | `Parametro(tipo, nome)` | |
| `bloco` | `Bloco(itens)` | posição: `cava`. Não é comando |
| `blocoMinya` / `blocoVola` | `Programa.minya` / `Programa.vola` (`Bloco`) | |
| `atribuicao` | `Atribuicao(alvo, valor)` | `alvo` = `Nome` ou `AcessoVetor` |
| `acao`: `ela pet` / `pet_lanca` / `pet_min` | `Impressao(modo, valor)` | |
| `acao`: `ela lúmë_dammë` | `Espera(duracao)` | |
| `acao`: `ela car_duimë` / `car_duinë` ... `han ID` | `EscritaRecurso(modo, valor, recurso)` | `recurso` é `Nome` |
| `acao`: `ela chamada` | `ComandoChamada(chamada)` | posição: `ela` |
| `inicioSerial` | `InicioSerial(taxa)` | |
| `condicional` | `Condicional(condicao, vinculo?, entao, senao?)` | `han ID` → `vinculo` |
| `selecao` / `caso` / `casoPadrao` | `Selecao(seletor, casos, padrao?)` / `Caso(valor, corpo)` | |
| `lacoEnquanto` | `Enquanto(condicao, corpo)` | |
| `lacoPara` | `Para(inicio?, condicao?, atualizacao?, corpo)` | `inicio`: `Variavel`, `Atribuicao` ou `ComandoChamada`; `atualizacao`: `Atribuicao` ou `ComandoChamada` |
| `lacoFaca` | `Faca(corpo, condicao)` | |
| `lacoContado` | `Contado(contagem, corpo)` | |
| `comandoInterrupcao` / `comandoContinuacao` | `Interrupcao` / `Continuacao` | |
| `comandoRetorno` | `Retorno(valor?)` | |
| `expressaoOu` / `E` / `Relacional` / `Aditiva` / `Multiplicativa` | `Binaria(operador, posicaoOperador, esquerda, direita)` | cadeia à esquerda: `a + b + c` = `(a + b) + c`; `posicao`: primeiro token do operando esquerdo (um `(` conta, como em `ctx.getStart()`); `posicaoOperador`: o token do operador, para onde apontam os diagnósticos de operação |
| `expressaoUnaria` | `Unaria(operador, operando)` | `abá` e `-` |
| `literal` | `Literal(categoria, lexema)` | `Categoria`: `INTEIRO`, `REAL`, `TEXTO`, `VERDADEIRO`, `FALSO`, `ALTO`, `BAIXO`; texto com aspas e escapes |
| `ID` (expressão) | `Nome` | |
| `acessoVetor` | `AcessoVetor(vetor, indice)` | `vetor` é `Nome` |
| `chamada` | `Chamada(funcao, argumentos)` | `funcao` é `Nome` |
| `conversao` | `Conversao(destino, operando)` | `destino` é `TipoSimples` numérico |
| `operacaoBits` | `OperacaoBits(operador, largura, primeiro, segundo?)` | `abá_min` tem só o primeiro |
| `duracao` | `Duracao(numerador, denominador)` | `lúmë(n, d)` |
| `leitura` | `Leitura(tipo, recurso?)` | `mapa_duimë X`, `mapa_duinë X` levam `Nome`; `mapa` e `lúmë_min` não |
| `listaVetor` | `ListaVetor(elementos)` | |
| `( expressao )` | (nenhum) | devolve o nó interno |

`Bloco` não é `Comando`: a gramática só o aceita onde o pede (corpos).

## Hierarquia (interfaces seladas)

`No` ← `ItemBloco` ← `Declaracao` (`Variavel`, `Constante`) e `Comando`
(`ComandoSimples`, `InicioPara` (o que cabe no início do `para`), `Acao`, `InicioSerial`, `Condicional`, `Selecao`, `Enquanto`, `Para`, `Faca`,
`Contado`, `Interrupcao`, `Continuacao`, `Retorno`). `Expressao` (com `Alvo`) e `TipoEscrito`
completam as famílias. Com `switch` por padrões, o compilador exige tratar todos os casos.
