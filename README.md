# Compilador Telerin

Trabalho Prático de Compiladores, Engenharia de Computação, IFF Campus Bom Jesus do Itabapoana.

Compilador da linguagem Telerin 1.0 para Arduino Mega 2560, em Java com ANTLR 4.13.2.

## Estrutura

```text
src/main/antlr4/br/edu/iff/telerin/
    TelerinLexer.g4       gramática léxica
    TelerinParser.g4      gramática sintática
src/main/java/br/edu/iff/telerin/
    Main.java             linha de comando
    AnaliseSintatica.java do texto à árvore do parser
    ConstrutorAst.java    da árvore do parser à AST
    ImpressoraAst.java    imprime a AST (--ast)
    ColetorErros.java     imprime os erros
    EstrategiaErros.java  mensagens de erro sintático em português
    ArvoreSintatica.java  imprime a árvore sintática
    ast/                  nós da árvore sintática abstrata (docs/ast_nos.md)
    semantica/            tipos, símbolos, escopos e passada de nomes (docs/regras_semanticas.md)
src/main/resources/exemplo.tel   exemplo usado sem argumentos
testes/lexico/            testes da análise léxica
testes/sintatico/         testes da análise sintática
testes/ast/               exemplos da AST com a saída esperada
```

## Compilar e executar

Requisitos: JDK 21+ e Maven.

```bash
mvn clean package                                                               # compila e roda os testes JUnit
java -jar target/telerin.jar testes/sintatico/validos/03_funcoes.tel            # árvore indentada
java -jar target/telerin.jar --lisp testes/sintatico/validos/03_funcoes.tel     # árvore em uma linha
java -jar target/telerin.jar --tokens testes/lexico/validos/01_programa_ola.tel # só os tokens
java -jar target/telerin.jar --ast testes/ast/01_precedencia.tel                 # AST com posições
sh testes/sintatico/rodar.sh                                                     # todos os testes sintáticos
```

Os erros saem como `arquivo:linha:coluna: erro léxico: descrição` ou `... erro sintático: descrição`. Se houver erro léxico, o parser não é executado.

| Código de saída | Significado |
|---|---|
| 0 | sem erros |
| 1 | erro de leitura, léxico ou sintático |
| 2 | uso incorreto |

## Precedência das expressões

| Nível | Regra | Operadores | Associatividade |
|---|---|---|---|
| 1 (menor) | `expressaoOu` | `heco_ye` | esquerda |
| 2 | `expressaoE` | `ye` | esquerda |
| 3 | `expressaoRelacional` | `<` `<=` `>` `>=` `==` `!=` | sem encadeamento |
| 4 | `expressaoAditiva` | `+` `-` | esquerda |
| 5 | `expressaoMultiplicativa` | `*` `/` `%` | esquerda |
| 6 | `expressaoUnaria` | `abá` `-` | direita |
| 7 (maior) | `expressaoPrimaria` | literais, nomes, chamadas, vetores, leituras, parênteses | - |

`a < b < c` é erro sintático. Erros de tipo, escopo e faixa de valores ficam para a análise semântica, então esses programas passam pelo parser (`testes/sintatico/semanticos/`).

## Árvore do parser e AST

A árvore do parser repete a gramática: tem um nó para cada regra aplicada e cada token, inclusive `cava`, `;` e os níveis de precedência por onde a expressão só passou. A AST guarda o que o programa significa. Em `canat a = 1 + 2 * 3;`, o token `1` está nove níveis abaixo de `expressao` na árvore do parser; na AST é filho direto da soma:

```text
Variavel a: canat @5:5
  Binaria SOMA @5:15 operador @5:17
    Literal INTEIRO 1 @5:15
    Binaria MULTIPLICACAO @5:19 operador @5:21
      Literal INTEIRO 2 @5:19
      Literal INTEIRO 3 @5:23
```

| Trecho | Na AST |
|---|---|
| `canat a = ... ;` | `Variavel` com nome, tipo e inicializador; `=` e `;` somem |
| `1 + 2 * 3` | `Binaria SOMA` com a `Binaria MULTIPLICACAO` à direita: a precedência virou a forma da árvore |
| `(1 + 2) * 3` | a soma passa a ser filha da multiplicação; os parênteses não geram nó |

Cada nó guarda a linha e a coluna do seu primeiro token (`@linha:coluna`), e a operação binária guarda também a do operador, para os diagnósticos. Os tipos de nós estão em `docs/ast_nos.md`; os exemplos da seção 23.3 (precedência, laço e função com chamada), em `testes/ast/`.
