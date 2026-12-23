package br.edu.iff.telerin.semantica.constantes;

import br.edu.iff.telerin.ast.Binaria;
import br.edu.iff.telerin.semantica.constantes.ValorConstante.Real;

// duinë em binary32. O float de Java é IEEE 754 de precisão simples e cada operação arredonda
// para o mais próximo (empate para o par), como pede a seção 6.1.1. Resultado infinito ou
// NaN é F-RANGE e não existe como constante; underflow para zero é aceito.
final class AritmeticaReal {

    private AritmeticaReal() {
    }

    // F-RANGE: nenhuma constante duinë pode ser infinita ou NaN.
    static Avaliacao finito(float valor) {
        if (!Float.isFinite(valor)) {
            return Avaliacao.falha("Resultado não finito em duinë");
        }
        return Avaliacao.ok(new Real(valor));
    }

    static Avaliacao binaria(Binaria.Operador operador, float a, float b) {
        return switch (operador) {
            case SOMA -> finito(a + b);
            case SUBTRACAO -> finito(a - b);
            case MULTIPLICACAO -> finito(a * b);
            // divisor zero (F-ZERO) já foi tratado por AvaliadorConstante
            case DIVISAO -> finito(a / b);
            case RESTO -> throw new IllegalArgumentException("% não existe em duinë");
            case MENOR, MENOR_IGUAL, MAIOR, MAIOR_IGUAL, IGUAL, DIFERENTE ->
                    AvaliadorConstante.comparar(operador, a < b ? -1 : a > b ? 1 : 0);
            case E, OU -> throw new IllegalArgumentException("Operador " + operador.lexema() + " não existe em duinë");
        };
    }
}
