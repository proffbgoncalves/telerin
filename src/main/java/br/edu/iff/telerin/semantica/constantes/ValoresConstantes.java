package br.edu.iff.telerin.semantica.constantes;

import br.edu.iff.telerin.ast.Expressao;
import java.math.BigInteger;
import java.util.Optional;

/**
 * Consulta "esta expressão é constante? qual o valor?" sobre expressões que a passada de tipos
 * já tipou. É a porta de entrada para quem precisa de valores constantes sem conhecer o
 * verificador: quem recebe um {@code ValoresConstantes} no construtor pode ser testado com
 * qualquer implementação (o {@code ResultadoTipos} pronto ou a {@code Sessao} em andamento).
 *
 * <p>Uma expressão é constante quando é literal, nome de constante anterior, ou operação pura
 * (operadores, conversões, bits, {@code lúmë(n, d)}, lista) sobre constantes. Chamada, leitura,
 * variável e acesso a vetor nunca são constantes. Expressão com erro também não tem valor.
 */
public interface ValoresConstantes {

    /** O valor, já calculado na largura e no sinal do tipo da expressão. */
    Optional<ValorConstante> valorConstante(Expressao expressao);

    /** O valor inteiro da expressão, se ela for constante e de tipo inteiro. */
    default Optional<BigInteger> constanteInteira(Expressao expressao) {
        return this.valorConstante(expressao).flatMap(valor -> valor instanceof ValorConstante.Inteiro inteiro
                ? Optional.of(inteiro.valor())
                : Optional.empty());
    }

    default boolean constante(Expressao expressao) {
        return this.valorConstante(expressao).isPresent();
    }
}
