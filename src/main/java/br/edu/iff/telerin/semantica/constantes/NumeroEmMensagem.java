package br.edu.iff.telerin.semantica.constantes;

import static java.util.Objects.requireNonNull;

import java.math.BigInteger;

/**
 * Como um número (ou o lexema de um literal) aparece nas mensagens de erro. Um literal de cem
 * mil dígitos é um programa válido para o analisador léxico; copiá-lo inteiro para o
 * diagnóstico produziria uma mensagem do tamanho do arquivo. Passando de {@link #LIMITE}
 * caracteres, mostra o começo e quantos dígitos (ou caracteres) o valor tem:
 * {@code 12345678901234567890…(100000 dígitos)}.
 */
public final class NumeroEmMensagem {

    /** Até este tamanho o número aparece inteiro. */
    public static final int LIMITE = 40;

    private static final int INICIO = 20;

    private NumeroEmMensagem() {
    }

    public static String de(BigInteger numero) {
        requireNonNull(numero, "numero");
        String digitos = numero.abs().toString();
        if (digitos.length() <= LIMITE) {
            return numero.toString();
        }
        String sinal = numero.signum() < 0 ? "-" : "";
        return sinal + digitos.substring(0, INICIO) + "…(" + digitos.length() + " dígitos)";
    }

    public static String de(String lexema) {
        requireNonNull(lexema, "lexema");
        if (lexema.length() <= LIMITE) {
            return lexema;
        }
        return lexema.substring(0, INICIO) + "…(" + lexema.length() + " caracteres)";
    }
}
