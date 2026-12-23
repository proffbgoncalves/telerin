package br.edu.iff.telerin.ast;

import static java.util.Objects.requireNonNull;

import java.util.Optional;

// Tipo sem vetor. A largura (canat<16>) só existe nos inteiros e fica como foi escrita.
public record TipoSimples(Posicao posicao, Base base, Optional<Inteiro> largura) implements TipoEscrito {

    // A palavra do Telerin de cada tipo, incluindo os cinco tipos de recurso.
    public enum Base {
        INTEIRO("canat"),
        BYTE("canat_min"),
        REAL("duinë"),
        LOGICO("né_lambë"),
        NIVEL("duimë_dammë"),
        DURACAO("lúmë"),
        INSTANTE("lúmë<lúmë_min>"),
        TEXTO("lambë"),
        OPCIONAL("mapa_min"),
        VAZIO("aba_car"),
        SAIDA_DIGITAL("leper_car"),
        ENTRADA_DIGITAL("leper_mapa"),
        ENTRADA_PULLUP("leper_duimë"),
        ENTRADA_ANALOGICA("duinë_mapa"),
        SAIDA_PWM("duinë_car");

        private final String palavra;

        Base(String palavra) {
            this.palavra = palavra;
        }

        public String palavra() {
            return palavra;
        }

        public boolean inteiro() {
            return this == INTEIRO || this == BYTE;
        }

        public boolean numerico() {
            return inteiro() || this == REAL;
        }

        public boolean recurso() {
            return ordinal() >= SAIDA_DIGITAL.ordinal();
        }
    }

    public TipoSimples {
        requireNonNull(posicao, "posicao");
        requireNonNull(base, "base");
        requireNonNull(largura, "largura");
        if (largura.isPresent() && !base.inteiro()) {
            throw new IllegalArgumentException("Só canat e canat_min têm largura: " + base.palavra());
        }
    }

    public TipoSimples(Posicao posicao, Base base) {
        this(posicao, base, Optional.empty());
    }
}
