#!/bin/sh
# Testa telerin_rt.h, o código auxiliar que acompanha o .ino gerado: compila com g++ e roda.
# Requer g++ (C++11). Uso: sh testes/execucao/rodar.sh
cd "$(dirname "$0")/../.." || exit 1
command -v g++ > /dev/null || { echo "g++ não encontrado"; exit 2; }

PASTA=$(mktemp -d) || exit 2
trap 'rm -rf "$PASTA"' EXIT

g++ -std=gnu++11 -Wall -Wextra -Werror -fsanitize=undefined -fno-sanitize-recover=all \
    -I testes/simulador -I src/main/resources/arduino \
    testes/execucao/telerin_rt_test.cpp -o "$PASTA/teste" || exit 1
"$PASTA/teste"
