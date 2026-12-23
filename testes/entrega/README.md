# Evidências da entrega

| Script | O que faz |
|---|---|
| `registrar.py` | roda os testes `.tel` de todas as etapas e grava `docs/entrega/resultados.md`, com entrada, esperado e observado de cada um |
| `empacotar.sh` | monta `target/telerin-entrega.zip` com fontes, jar e arquivos gerados |

```bash
mvn clean package
python3 testes/entrega/registrar.py                         # Etapas 1 a 6 (precisa de Python 3.9+ e g++)
python3 testes/entrega/registrar.py --arduino arduino-cli   # inclui os três pares compilados para o Mega
sh testes/entrega/empacotar.sh                              # a partir de um clone, sem mudanças pendentes
```

- O esperado vem dos próprios testes: tabela do `testes/lexico/README.md`, cabeçalho `// Esperado:` de cada `.tel` ou arquivo `.esperado`. O observado é a resposta do compilador naquela execução.
- `registrar.py` termina com código 1 se algum teste falhar, e marca a linha com **NÃO**.
- Toda entrada inválida é também compilada com `--saida` numa pasta que já tem um `.ino` antigo: nenhum pode sobrar.
- Sem `--arduino`, a seção da Etapa 7 não aparece em `resultados.md`; não grave essa versão no repositório.
