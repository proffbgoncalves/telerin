package br.edu.iff.telerin.semantica.tipo;

// Tipos sem parâmetros. NUMERAL é o inteiro ainda sem tipo (adota o do contexto); ERRO é o
// tipo de uma expressão com erro já reportado.
public enum Basico implements TipoSemantico {
    REAL("duinë"),
    LOGICO("né_lambë"),
    NIVEL("duimë_dammë"),
    DURACAO("lúmë"),
    INSTANTE("lúmë<lúmë_min>"),
    TEXTO("lambë"),
    OPCIONAL("mapa_min"),
    VAZIO("aba_car"),
    NUMERAL("numeral"),
    ERRO("<erro>");

    private final String palavra;

    Basico(String palavra) {
        this.palavra = palavra;
    }

    @Override
    public String toString() {
        return palavra;
    }
}
