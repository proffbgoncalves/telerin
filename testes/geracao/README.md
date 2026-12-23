# Testes do código gerado (Etapa 6)

```bash
mvn clean package
sh testes/geracao/rodar.sh    # precisa de g++
```

Cada programa é traduzido, compilado e executado no simulador. Os eventos são comparados com o `.esperado`, escrito a partir das regras do enunciado e não da saída do compilador. O formato dos eventos e do `.entrada` está em `testes/simulador/README.md`.

- `01` a `03`: os três pares da Etapa 6, com o `.ino` gerado ao lado.
- `04` a `10`: um assunto por arquivo.
- `falhas/`: um programa por código de falha, mais variações. O esperado é uma única linha `ERR`, as saídas desligadas e nada depois.

O script também gera e executa os programas válidos de `testes/semantico` e `testes/ri`. Neles só confere que compilam e terminam.

Depois de mudar o gerador, os `.ino` dos pares ficam desatualizados e o script acusa. Confira a diferença e gere de novo com `--saida`.
