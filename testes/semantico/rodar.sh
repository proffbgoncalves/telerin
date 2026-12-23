#!/bin/sh
# Roda os testes semânticos e confere o resultado esperado:
#   validos/    -> código de saída 0;
#   invalidos/  -> código de saída 1, nada na saída padrão e "erro semântico"
#                  na linha e com o trecho do cabeçalho do arquivo:
#                  // Esperado: erro semântico na linha N: <trecho da mensagem>
# Requer o jar gerado por "mvn clean package".
# Uso: sh testes/semantico/rodar.sh
cd "$(dirname "$0")/../.." || exit 1
JAR=target/telerin.jar
[ -f "$JAR" ] || { echo "gere o jar antes: mvn clean package"; exit 2; }

SAIDA=$(mktemp) || exit 2
trap 'rm -f "$SAIDA"' EXIT

falhas=0
total=0

falhou() {
    echo "FALHOU ($1): $arquivo"
    falhas=$((falhas + 1))
}

for arquivo in testes/semantico/validos/*.tel; do
    total=$((total + 1))
    if ! java -jar "$JAR" "$arquivo" > /dev/null 2> /dev/null; then
        falhou "deveria aceitar"
    fi
done

for arquivo in testes/semantico/invalidos/*.tel; do
    total=$((total + 1))
    cabecalho=$(head -n 1 "$arquivo")
    linha=$(echo "$cabecalho" | sed -n 's|^// Esperado: erro semântico na linha \([0-9][0-9]*\).*|\1|p')
    trecho=$(echo "$cabecalho" | sed -n 's|^// Esperado: erro semântico na linha [0-9][0-9]*: ||p')
    if [ -z "$linha" ] || [ -z "$trecho" ]; then
        falhou "cabeçalho sem a linha ou o trecho esperado"
        continue
    fi

    erro=$(java -jar "$JAR" "$arquivo" 2>&1 > "$SAIDA")
    codigo=$?
    na_linha=$(echo "$erro" | grep "^$arquivo:$linha:[0-9][0-9]*: erro semântico: ")
    if [ "$codigo" -eq 0 ]; then
        falhou "aceito, falta a regra"
    elif [ "$codigo" -ne 1 ]; then
        falhou "código de saída $codigo, esperado 1"
    elif ! echo "$erro" | grep -q "erro semântico"; then
        falhou "rejeitado antes da semântica"
    elif [ -z "$na_linha" ]; then
        falhou "sem erro semântico na linha $linha"
    elif ! echo "$na_linha" | grep -qF -- "$trecho"; then
        falhou "mensagem sem o trecho '$trecho'"
    elif [ -s "$SAIDA" ]; then
        falhou "imprimiu saída apesar do erro"
    fi
done

echo "$((total - falhas)) de $total testes passaram"
[ "$falhas" -eq 0 ]
