#!/bin/sh
# Gera o .ino de cada programa, executa no simulador e compara os eventos com o .esperado.
# Os programas válidos de testes/semantico e testes/ri só precisam compilar e rodar até o fim.
# Uso: sh testes/geracao/rodar.sh (depois de mvn clean package)
# JAVA escolhe o java (padrão: o do PATH). No WSL sem Java, serve o do Windows:
#   JAVA="/mnt/c/Program Files/Eclipse Adoptium/jdk-21.../bin/java.exe" sh testes/geracao/rodar.sh
# Detalhes, e TEL_UBSAN e TEL_TEMPO_LIMITE, em testes/geracao/README.md.
cd "$(dirname "$0")/../.." || exit 1
JAR=target/telerin.jar
JAVA=${JAVA:-java}
export JAVA

# Um teste. A saída vai para um arquivo próprio porque os testes rodam em paralelo.
testar() {
    tel=$1
    base=${tel%.tel}
    pasta=$SAIDA/$(echo "$base" | tr / _)
    mkdir "$pasta"
    {
        # O java do Windows responde com \ e CRLF; o g++ do WSL precisa de / e sem CR.
        ino=$("$JAVA" -jar "$JAR" --saida "$pasta" "$tel") || { echo "FALHOU (não gerou): $tel"; return; }
        ino=$(printf '%s' "$ino" | tr -d '\r' | tr '\\' /)
        if [ -f "$base.ino" ]; then
            diff -u "$base.ino" "$ino" || { echo "FALHOU (o .ino guardado está desatualizado): $tel"; return; }
        fi
        entrada=
        [ -f "$base.entrada" ] && entrada=$base.entrada
        sh testes/simulador/executar.sh "$ino" ${entrada:+"$entrada"} > "$pasta/obtido"
        codigo=$?
        [ "$codigo" -eq 0 ] || { echo "FALHOU (executar.sh saiu com $codigo): $tel"; return; }
        case $tel in
            testes/geracao/*) diff -u "$base.esperado" "$pasta/obtido" \
                || { echo "FALHOU (eventos diferentes): $tel"; return; } ;;
        esac
        touch "$pasta/passou"
    } > "$pasta/relatorio" 2>&1
}

# Chamada interna do xargs, abaixo.
if [ "$1" = --um ]; then
    SAIDA=$2
    testar "$3"
    exit 0
fi

[ -f "$JAR" ] || { echo "$JAR não encontrado; rode mvn clean package"; exit 2; }
command -v "$JAVA" > /dev/null || { echo "$JAVA não encontrado; indique o java em JAVA"; exit 2; }
command -v g++ > /dev/null || { echo "g++ não encontrado"; exit 2; }
# Testa o g++ uma vez e exporta TEL_UBSAN para os executar.sh: o aviso, se houver, sai só aqui.
. testes/simulador/ubsan.sh

# Dentro de target/ e com caminho relativo: o java do Windows, chamado do WSL, não enxerga o /tmp.
SAIDA=$(mktemp -d target/geracao.XXXXXX) || exit 2
trap 'rm -rf "$SAIDA"' EXIT
ls testes/geracao/*.tel testes/geracao/falhas/*.tel testes/semantico/validos/*.tel testes/ri/*.tel > "$SAIDA/lista"
xargs -P "$(nproc)" -n 1 sh testes/geracao/rodar.sh --um "$SAIDA" < "$SAIDA/lista"

total=$(wc -l < "$SAIDA/lista")
passaram=$(ls "$SAIDA"/*/passou 2> /dev/null | wc -l)
cat "$SAIDA"/*/relatorio
if [ "$TEL_UBSAN" = sim ]; then
    verificador="com -fsanitize=undefined"
else
    verificador="SEM -fsanitize=undefined"
fi
echo "$passaram de $total testes passaram ($verificador)"
[ "$passaram" -eq "$total" ]
