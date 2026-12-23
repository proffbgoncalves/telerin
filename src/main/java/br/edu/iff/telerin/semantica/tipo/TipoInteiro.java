package br.edu.iff.telerin.semantica.tipo;

import java.math.BigInteger;

// canat (com sinal) e canat_min (sem sinal), nas larguras 8, 16 e 32.
public record TipoInteiro(boolean comSinal, int largura) implements TipoSemantico {

    public static final TipoInteiro CANAT = new TipoInteiro(true, 32);
    public static final TipoInteiro CANAT_MIN = new TipoInteiro(false, 8);

    public TipoInteiro {
        if (!larguraValida(largura)) {
            throw new IllegalArgumentException("Largura inválida: " + largura);
        }
    }

    public static boolean larguraValida(long largura) {
        return largura == 8 || largura == 16 || largura == 32;
    }

    // Menor valor da faixa: -2^(w-1) com sinal, 0 sem sinal.
    public BigInteger minimo() {
        return comSinal ? BigInteger.ONE.shiftLeft(largura - 1).negate() : BigInteger.ZERO;
    }

    // Maior valor da faixa: 2^(w-1)-1 com sinal, 2^w-1 sem sinal.
    public BigInteger maximo() {
        return comSinal
                ? BigInteger.ONE.shiftLeft(largura - 1).subtract(BigInteger.ONE)
                : BigInteger.ONE.shiftLeft(largura).subtract(BigInteger.ONE);
    }

    public boolean cabe(BigInteger valor) {
        return valor.compareTo(minimo()) >= 0 && valor.compareTo(maximo()) <= 0;
    }

    // Do jeito que o programador escreve: canat e canat_min omitem a largura padrão.
    @Override
    public String toString() {
        String palavra = comSinal ? "canat" : "canat_min";
        int padrao = comSinal ? 32 : 8;
        return largura == padrao ? palavra : palavra + "<" + largura + ">";
    }
}
