#!/bin/sh
# Compila um .ino no PC com o Arduino falso e o executa. Os eventos saem na saída padrão.
# Uso: sh testes/simulador/executar.sh programa.ino [programa.entrada]
# Código de saída: 0 terminou; 1 o verificador de comportamento indefinido parou o programa;
# 2 uso errado; 3 o simulador recusou (entrada malformada, serial antes de begin, pino sem ADC ou
# PWM, ações demais); 4 não compilou; 124 passou de TEL_TEMPO_LIMITE segundos; outro, o programa
# abortou de outro jeito.
SIMULADOR=$(dirname "$0")
INO=$1
[ -f "$INO" ] || { echo "uso: $0 programa.ino [entrada]" >&2; exit 2; }
shift

# Define TEL_UBSAN. Sem o verificador no g++, avisa uma vez e compila sem ele.
. "$SIMULADOR/ubsan.sh"
OPCOES=
# -fsanitize=undefined: overflow e afins param o teste em vez de dar um valor qualquer.
[ "$TEL_UBSAN" = sim ] && OPCOES="-fsanitize=undefined -fno-sanitize-recover=all"
# No Windows, o executável carregaria a primeira libstdc++-6.dll do PATH, que no Git Bash é a do
# Git e não a do g++ usado; se as versões diferem, ele nem abre (código 127). Estático, não depende.
case $(g++ -dumpmachine) in
    *mingw*) OPCOES="$OPCOES -static" ;;
esac

# Uma pasta, e não um arquivo: no Windows o g++ acrescenta .exe ao nome e o trap não o apagaria.
PASTA=$(mktemp -d) || exit 2
trap 'rm -rf "$PASTA"' EXIT

# -include: a IDE do Arduino também põe Arduino.h no começo do .ino.
# OPCOES fica sem aspas de propósito: são várias opções, ou nenhuma.
g++ -std=gnu++11 -Wall -Werror $OPCOES \
    -I "$SIMULADOR" -I "$(dirname "$INO")" -include Arduino.h \
    -x c++ "$INO" "$SIMULADOR/simulador.cpp" -o "$PASTA/programa.exe" || exit 4
timeout "${TEL_TEMPO_LIMITE:-10}" "$PASTA/programa.exe" "$@"
