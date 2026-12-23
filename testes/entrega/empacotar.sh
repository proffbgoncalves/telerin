#!/bin/sh
# Monta target/telerin-entrega.zip: fontes do commit atual, jar e arquivos gerados (seção 23.8).
# Uso, depois de mvn clean package: sh testes/entrega/empacotar.sh
set -eu
cd "$(dirname "$0")/../.."

if [ -n "$(git status --porcelain)" ]; then
    echo "há mudanças sem commit: o pacote leva só o que está no commit atual" >&2
    exit 1
fi
if [ ! -f target/telerin.jar ]; then
    echo "target/telerin.jar não encontrado; rode mvn clean package" >&2
    exit 1
fi

montagem=target/entrega
rm -rf "$montagem" target/telerin-entrega.zip
gerados="$montagem/telerin/gerados"
mkdir -p "$gerados/antlr" "$gerados/arduino"

git archive --format=tar HEAD | tar -xf - -C "$montagem/telerin"
cp target/telerin.jar "$gerados/"

cp target/generated-sources/antlr4/br/edu/iff/telerin/*.java "$gerados/antlr/"

for programa in testes/geracao/*.tel; do
    java -jar target/telerin.jar --saida "$gerados/arduino" "$programa" > /dev/null
done

(cd "$montagem" && "${JAR:-jar}" --create --no-manifest --file ../telerin-entrega.zip telerin)
echo target/telerin-entrega.zip
