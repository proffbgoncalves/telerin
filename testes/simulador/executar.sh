#!/bin/sh
# Compila um .ino no PC com o Arduino falso e o executa. Os eventos saem na saída padrão.
# Uso: sh testes/simulador/executar.sh programa.ino [programa.entrada]
SIMULADOR=$(dirname "$0")
INO=$1
[ -f "$INO" ] || { echo "uso: $0 programa.ino [entrada]" >&2; exit 2; }
shift

EXECUTAVEL=$(mktemp) || exit 2
trap 'rm -f "$EXECUTAVEL"' EXIT

# -include: a IDE do Arduino também põe Arduino.h no começo do .ino.
# -fsanitize=undefined: overflow e afins param o teste em vez de dar um valor qualquer.
g++ -std=gnu++11 -Wall -Werror -fsanitize=undefined -fno-sanitize-recover=all \
    -I "$SIMULADOR" -I "$(dirname "$INO")" -include Arduino.h \
    -x c++ "$INO" "$SIMULADOR/simulador.cpp" -o "$EXECUTAVEL" || exit 1
timeout 10 "$EXECUTAVEL" "$@"
