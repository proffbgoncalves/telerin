# Testes do código gerado (Etapa 6)

```bash
mvn clean package
sh testes/geracao/rodar.sh    # precisa de java, g++ e timeout
```

Cada programa é traduzido, compilado e executado no simulador. Os eventos são comparados com o `.esperado`, escrito a partir das regras do enunciado e não da saída do compilador. O formato dos eventos e do `.entrada` está em `testes/simulador/README.md`.

- `01` a `03`: os três pares da Etapa 6, com o `.ino` gerado ao lado.
- `04` a `10`: um assunto por arquivo.
- `falhas/`: um programa por código de falha, mais variações. O esperado é uma única linha `ERR`, as saídas desligadas e nada depois.

O script também gera e executa os programas válidos de `testes/semantico` e `testes/ri`. Neles só confere que compilam e terminam.

Depois de mudar o gerador, os `.ino` dos pares ficam desatualizados e o script acusa. Confira a diferença e gere de novo com `--saida`.

## Windows e WSL

No Windows (Git Bash), o `g++` do MinGW não tem o verificador de comportamento indefinido: o script avisa uma vez e roda sem ele. A prova completa é no Linux ou no Ubuntu do WSL, que têm o verificador. Se o WSL não tiver Java, use o do Windows pela variável `JAVA`, a partir da cópia do repositório em `/mnt/c`:

```bash
# No Windows: gera o jar
mvn clean package
# No WSL, na mesma pasta vista por /mnt/c
cd /mnt/c/caminho/do/telerin
JAVA="/mnt/c/Program Files/Eclipse Adoptium/jdk-21.0.12.101-hotspot/bin/java.exe" sh testes/geracao/rodar.sh
```

Para isso funcionar, a pasta temporária do script fica em `target/geracao.XXXXXX` (o `java.exe` não enxerga o `/tmp` do Linux) e é apagada no fim; o caminho que o `java.exe` devolve, com `\` e CRLF, é convertido. Os `.sh` são guardados com LF (`.gitattributes`), senão o `sh` do WSL não os lê.

| Variável | Para quê | Padrão |
|---|---|---|
| `JAVA` | o `java` que roda o jar | `java` do `PATH` |
| `TEL_UBSAN` | `sim` ou `nao`, sem testar o `g++` | testa |
| `TEL_TEMPO_LIMITE` | segundos que cada programa pode rodar | 10 |

A última linha diz quantos passaram e se foi `com` ou `SEM -fsanitize=undefined`.
