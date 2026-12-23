package br.edu.iff.telerin.semantica.tipos;

import br.edu.iff.telerin.ast.Binaria;
import br.edu.iff.telerin.ast.Unaria;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import java.util.Optional;

// Tabela do que cada operador aceita e produz (seções 6.1.2, 22.3 e 22.4). Sem promoção:
// os dois operandos têm exatamente o mesmo tipo. Devolve vazio quando o operador não combina
// com os tipos; quem chama monta a mensagem. Operandos ERRO nunca chegam aqui.
final class RegrasDeOperadores {

    private RegrasDeOperadores() {
    }

    static Optional<TipoSemantico> unaria(Unaria.Operador operador, TipoSemantico operando) {
        boolean aceita = switch (operador) {
            case NEGACAO_LOGICA -> operando == Basico.LOGICO;
            case MENOS -> inteiro(operando) || operando == Basico.REAL;
        };
        return aceita ? Optional.of(operando) : Optional.empty();
    }

    static Optional<TipoSemantico> binaria(Binaria.Operador operador, TipoSemantico esquerda,
                                           TipoSemantico direita) {
        // a única aritmética de instantes: instanteFinal - instanteInicial é uma duração
        if (operador == Binaria.Operador.SUBTRACAO && esquerda == Basico.INSTANTE
                && direita == Basico.INSTANTE) {
            return Optional.of(Basico.DURACAO);
        }
        if (!esquerda.equals(direita)) {
            return Optional.empty();
        }
        if (operador.logico()) {
            return esquerda == Basico.LOGICO ? Optional.of(Basico.LOGICO) : Optional.empty();
        }
        if (operador.aritmetico()) {
            return aritmetica(operador, esquerda) ? Optional.of(esquerda) : Optional.empty();
        }
        return comparavel(operador, esquerda) ? Optional.of(Basico.LOGICO) : Optional.empty();
    }

    // Inteiros: todas as cinco operações. duinë: sem resto. Durações: só soma e subtração.
    private static boolean aritmetica(Binaria.Operador operador, TipoSemantico tipo) {
        if (inteiro(tipo)) {
            return true;
        }
        if (tipo == Basico.REAL) {
            return operador != Binaria.Operador.RESTO;
        }
        return tipo == Basico.DURACAO
                && (operador == Binaria.Operador.SOMA || operador == Binaria.Operador.SUBTRACAO);
    }

    // Ordem: inteiros, duinë e durações. Igualdade: também lógicos e níveis. Texto, vetores,
    // recursos, opcionais e instantes não se comparam.
    private static boolean comparavel(Binaria.Operador operador, TipoSemantico tipo) {
        boolean ordenavel = inteiro(tipo) || tipo == Basico.REAL || tipo == Basico.DURACAO;
        if (operador.igualdade()) {
            return ordenavel || tipo == Basico.LOGICO || tipo == Basico.NIVEL;
        }
        return ordenavel;
    }

    static boolean inteiro(TipoSemantico tipo) {
        return tipo instanceof TipoInteiro;
    }
}
