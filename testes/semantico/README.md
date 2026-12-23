# Testes da análise semântica (Etapa 4)

```bash
mvn clean package
sh testes/semantico/rodar.sh
```

- `validos/`: programas que a semântica aceita (código 0).
- `invalidos/`: programas aceitos por lexer e parser e rejeitados pela semântica (código 1, sem saída). A primeira linha diz a linha do erro e um trecho da mensagem:

  ```text
  // Esperado: erro semântico na linha N: <trecho da mensagem>
  ```

Enquanto uma regra não existe, o script lista o teste como `aceito, falta a regra`.

Quando o erro não tem uma linha óbvia: recursão aponta para a chamada que fecha o ciclo; falta de retorno, para o nome da função; `minya_lambë` fora do lugar, para o próprio `minya_lambë`.

## Triagem dos válidos da Etapa 2

Os programas de `testes/sintatico/validos/` testam só a sintaxe. Quatro violam regras semânticas; a regra do enunciado prevalece, e o programa foi corrigido na cópia daqui. As linhas são as do arquivo original.

| Arquivo | Linha | Problema | Seção |
|---|---|---|---|
| `02_declaracoes_tipos.tel` | 15, 17, 26 | variável global sem inicializador | 22.2 |
| `02_declaracoes_tipos.tel` | 23 | instante global nunca iniciado em `minya` | 22.2 |
| `02_declaracoes_tipos.tel` | 24 | opcional global | 22.4 |
| `04_condicao_selecao.tel` | 10 | opcional global | 22.4 |
| `04_condicao_selecao.tel` | 41 | `lanca` em seleção fora de laço | 22.6 |
| `06_vetores_expressoes.tel` | 12, 27 | instante global iniciado em `vola`, não em `minya` | 22.2 |
| `06_vetores_expressoes.tel` | 25 | leitura analógica (`canat_min<16>`) em `canat` | 22.3, 22.5 |
| `06_vetores_expressoes.tel` | 26 | opcional em `canat` | 22.4 |
| `06_vetores_expressoes.tel` | 30 | índice 19 em vetor de 3 (falha de execução) | 22.6 |
| `e10_trechos_das_secoes.tel` | 14, 17 | parâmetros repetem nomes globais (sombreamento) | 22.2 |
