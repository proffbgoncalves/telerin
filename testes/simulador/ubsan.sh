# Incluído (com .) por executar.sh e pelos rodar.sh: decide se o g++ compila e liga com
# -fsanitize=undefined. O g++ do MinGW no Windows não traz a libubsan; o do Linux (e do WSL) traz.
# Define e exporta TEL_UBSAN (sim ou nao). Quem já recebeu a variável não testa de novo nem avisa:
# assim o rodar.sh avisa uma vez, e não a cada programa.
case ${TEL_UBSAN:-} in
    sim | nao) ;;
    '')
        tel_sonda=$(mktemp -d) || exit 2
        echo 'int main() { return 0; }' > "$tel_sonda/vazio.cpp"
        if g++ -fsanitize=undefined -fno-sanitize-recover=all "$tel_sonda/vazio.cpp" \
                -o "$tel_sonda/vazio.exe" > /dev/null 2>&1; then
            TEL_UBSAN=sim
        else
            TEL_UBSAN=nao
            echo "aviso: este g++ não liga com -fsanitize=undefined; o comportamento indefinido" \
                "do .ino NÃO está sendo verificado (veja testes/simulador/README.md)" >&2
        fi
        rm -rf "$tel_sonda"
        ;;
    *) echo "TEL_UBSAN deve ser sim ou nao, não '$TEL_UBSAN'" >&2; exit 2 ;;
esac
export TEL_UBSAN
