#!/bin/sh
# Executa cada .ino de exemplos/ no simulador e compara os eventos com o .esperado.
# Também confere que a comparação acusa uma sequência diferente: a mesma saída é comparada com o
# .esperado sem o último evento e com o primeiro evento levado para o fim.
# Uso: sh testes/simulador/rodar.sh
cd "$(dirname "$0")" || exit 1
command -v g++ > /dev/null || { echo "g++ não encontrado"; exit 2; }
. ./ubsan.sh

PASTA=$(mktemp -d) || exit 2
trap 'rm -rf "$PASTA"' EXIT

# A mesma comparação para o teste e para a prova de que ela acusa diferenças.
comparar() {
    diff -u "$1" "$2"
}

falhas=0
total=0
for ino in exemplos/*.ino; do
    total=$((total + 1))
    base=${ino%.ino}
    entrada=
    [ -f "$base.entrada" ] && entrada=$base.entrada
    sed '$d' "$base.esperado" > "$PASTA/sem_o_ultimo"
    awk 'NR == 1 { primeiro = $0; next } { print } END { print primeiro }' "$base.esperado" \
        > "$PASTA/fora_de_ordem"
    sh executar.sh "$ino" ${entrada:+"$entrada"} > "$PASTA/obtido"
    codigo=$?
    if [ "$codigo" -ne 0 ]; then
        echo "FALHOU (executar.sh saiu com $codigo): $ino"
        falhas=$((falhas + 1))
    elif ! comparar "$base.esperado" "$PASTA/obtido"; then
        echo "FALHOU (eventos diferentes): $ino"
        falhas=$((falhas + 1))
    elif comparar "$PASTA/sem_o_ultimo" "$PASTA/obtido" > /dev/null \
            || comparar "$PASTA/fora_de_ordem" "$PASTA/obtido" > /dev/null; then
        echo "FALHOU (a comparação não percebe uma sequência diferente): $ino"
        falhas=$((falhas + 1))
    fi
done
if [ "$TEL_UBSAN" = sim ]; then
    verificador="com -fsanitize=undefined"
else
    verificador="SEM -fsanitize=undefined"
fi
echo "$((total - falhas)) de $total testes passaram ($verificador)"
[ "$falhas" -eq 0 ]
