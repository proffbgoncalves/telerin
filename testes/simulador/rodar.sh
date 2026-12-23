#!/bin/sh
# Executa cada .ino de exemplos/ no simulador e compara os eventos com o .esperado.
# Também confere que uma diferença na sequência é acusada. Uso: sh testes/simulador/rodar.sh
cd "$(dirname "$0")" || exit 1
command -v g++ > /dev/null || { echo "g++ não encontrado"; exit 2; }

OBTIDO=$(mktemp) || exit 2
trap 'rm -f "$OBTIDO"' EXIT

falhas=0
total=0
for ino in exemplos/*.ino; do
    total=$((total + 1))
    base=${ino%.ino}
    if ! sh executar.sh "$ino" "$base.entrada" > "$OBTIDO"; then
        echo "FALHOU (não compilou ou não terminou): $ino"
        falhas=$((falhas + 1))
    elif ! diff -u "$base.esperado" "$OBTIDO"; then
        echo "FALHOU (eventos diferentes): $ino"
        falhas=$((falhas + 1))
    elif sed 's/HIGH/LOW/' "$base.esperado" | cmp -s - "$OBTIDO"; then
        echo "FALHOU (a comparação não percebe diferenças): $ino"
        falhas=$((falhas + 1))
    fi
done
echo "$((total - falhas)) de $total testes passaram"
[ "$falhas" -eq 0 ]
