package br.edu.iff.telerin.semantica.tipo;

// O que um recurso da placa sabe fazer; é o que um parâmetro de capacidade exige do argumento.
public enum Capacidade {
    SAIDA_DIGITAL("leper_car"),
    ENTRADA_DIGITAL("leper_mapa"),
    ENTRADA_PULLUP("leper_duimë"),
    ENTRADA_ANALOGICA("duinë_mapa"),
    SAIDA_PWM("duinë_car");

    private final String palavra;

    Capacidade(String palavra) {
        this.palavra = palavra;
    }

    public String palavra() {
        return palavra;
    }

    public boolean entradaDigital() {
        return this == ENTRADA_DIGITAL || this == ENTRADA_PULLUP;
    }
}
