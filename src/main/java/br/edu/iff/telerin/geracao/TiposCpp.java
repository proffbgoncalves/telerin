package br.edu.iff.telerin.geracao;

import br.edu.iff.telerin.ri.Imediato;
import br.edu.iff.telerin.semantica.constantes.ValorConstante;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipo.TipoRecurso;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import br.edu.iff.telerin.semantica.tipo.Vetor;
import java.math.BigInteger;
import java.util.stream.Collectors;

// Tipos e valores constantes em C++. A largura é sempre explícita: no Mega, int tem 16 bits.
final class TiposCpp {

    private TiposCpp() {
    }

    static String tipo(TipoSemantico tipo) {
        return switch (tipo) {
            case TipoInteiro inteiro -> (inteiro.comSinal() ? "int" : "uint") + inteiro.largura() + "_t";
            case Vetor vetor -> "tel_vetor<" + tipo(vetor.elemento()) + ", " + vetor.tamanho() + ">";
            case TipoRecurso recurso -> "uint8_t"; // o número do pino
            case Basico basico -> switch (basico) {
                case REAL -> "float";
                case LOGICO -> "bool";
                case NIVEL -> "uint8_t"; // HIGH ou LOW
                case DURACAO, INSTANTE -> "uint32_t"; // milissegundos
                case OPCIONAL -> "tel_opcional";
                case VAZIO -> "void";
                case TEXTO, NUMERAL, ERRO -> throw new IllegalArgumentException("Tipo sem forma em C++: " + basico);
            };
        };
    }

    static String literal(Imediato imediato) {
        return literal(imediato.valor(), imediato.tipo());
    }

    // Depois de "T nome =" o tipo do vetor já está escrito.
    static String inicializador(Imediato imediato) {
        String literal = literal(imediato);
        return imediato.valor() instanceof ValorConstante.Vetor ? literal.substring(literal.indexOf('{')) : literal;
    }

    private static String literal(ValorConstante valor, TipoSemantico tipo) {
        return switch (valor) {
            case ValorConstante.Inteiro inteiro -> inteiro(inteiro.valor(), (TipoInteiro) tipo);
            case ValorConstante.Real real -> real.valor() + "f";
            case ValorConstante.Logico logico -> logico.valor() ? "true" : "false";
            case ValorConstante.Nivel nivel -> nivel.alto() ? "HIGH" : "LOW";
            case ValorConstante.Duracao duracao -> duracao.milissegundos() + "UL";
            case ValorConstante.Texto texto -> texto(texto.lexema());
            case ValorConstante.Vetor vetor -> tipo(tipo) + vetor.elementos().stream()
                    .map(elemento -> literal(elemento, ((Vetor) tipo).elemento()))
                    .collect(Collectors.joining(", ", "{{", "}}"));
        };
    }

    // Sem o sufixo, 40000 e 1 teriam tipos diferentes no Mega. O menor valor de 32 bits não tem
    // literal próprio em C++: -2147483648 é o oposto de um número que não cabe em long.
    private static String inteiro(BigInteger valor, TipoInteiro tipo) {
        String sufixo = (tipo.comSinal() ? "" : "U") + (tipo.largura() == 32 ? "L" : "");
        if (tipo.comSinal() && tipo.largura() > 8 && valor.equals(tipo.minimo())) {
            return "(" + valor.add(BigInteger.ONE) + sufixo + " - 1)";
        }
        return valor + sufixo;
    }

    // Os escapes de Telerin são os de C++. "??=" e parecidos são trígrafos, que algumas versões trocam.
    private static String texto(String lexema) {
        return "F(" + lexema.replace("??", "?\\?") + ")";
    }
}
