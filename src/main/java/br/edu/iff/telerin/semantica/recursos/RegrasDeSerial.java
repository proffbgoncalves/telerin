package br.edu.iff.telerin.semantica.recursos;

import static java.util.Objects.requireNonNull;

import br.edu.iff.telerin.ast.Bloco;
import br.edu.iff.telerin.ast.Impressao;
import br.edu.iff.telerin.ast.InicioSerial;
import br.edu.iff.telerin.ast.ItemBloco;
import br.edu.iff.telerin.ast.Leitura;
import br.edu.iff.telerin.ast.No;
import br.edu.iff.telerin.ast.Programa;
import java.math.BigInteger;
import java.util.List;
import java.util.Set;

// A UART0 (seções 10.2 e 22.5): havendo qualquer operação serial no arquivo, minya começa com
// exatamente um minya_lambë, de taxa aceita. Os pinos 0 e 1 reservados ficam em RegrasDePino.
// A taxa é um numeral (Inteiro), não uma expressão: a sessão de tipos não entra aqui.
final class RegrasDeSerial {

    private static final Set<BigInteger> TAXAS = Set.of(
            BigInteger.valueOf(9600), BigInteger.valueOf(19200), BigInteger.valueOf(38400),
            BigInteger.valueOf(57600), BigInteger.valueOf(115200));

    private final Relator relator;

    RegrasDeSerial(Relator relator) {
        this.relator = requireNonNull(relator, "relator");
    }

    // Conta o arquivo todo: impressão, leitura serial ou minya_lambë, mesmo em função nunca chamada.
    // Leitura serial num inicializador global ou de recurso não conta de propósito: esses valores
    // são constantes fechadas (seção 22.2), e a leitura já é rejeitada ali.
    static boolean usaSerial(Programa programa) {
        return Percurso.corpos(programa).stream()
                .flatMap(corpo -> Percurso.nos(corpo).stream())
                .anyMatch(RegrasDeSerial::operacaoSerial);
    }

    private static boolean operacaoSerial(No no) {
        return no instanceof Impressao
                || no instanceof InicioSerial
                || (no instanceof Leitura leitura && leitura.tipo() == Leitura.Tipo.SERIAL);
    }

    void verificar(Programa programa, boolean usaSerial) {
        Bloco minya = programa.minya();
        List<InicioSerial> inicios = Percurso.corpos(programa).stream()
                .flatMap(corpo -> Percurso.nos(corpo).stream())
                .filter(InicioSerial.class::isInstance)
                .map(InicioSerial.class::cast)
                .toList();
        inicios.forEach(inicio -> this.verificarInicio(inicio, minya));
        this.verificarTopoDeMinya(minya);
        // Um minya_lambë fora do lugar já manda colocá-lo em minya: só sem nenhum se aponta a falta.
        if (usaSerial && inicios.isEmpty()) {
            this.relator.reportar(minya, "Operação serial exige minya_lambë como primeiro item de minya");
        }
    }

    private void verificarInicio(InicioSerial inicio, Bloco minya) {
        BigInteger taxa = inicio.taxa().valor();
        if (!TAXAS.contains(taxa)) {
            this.relator.reportar(inicio.taxa(),
                    "Taxa serial inválida: " + taxa + " (use 9600, 19200, 38400, 57600 ou 115200)");
        }
        if (minya.itens().stream().noneMatch(item -> item == inicio)) {
            this.relator.reportar(inicio, "minya_lambë só é permitido como primeiro item de minya");
        }
    }

    // O primeiro minya_lambë do topo tem de ser o item 0; os seguintes são repetição.
    private void verificarTopoDeMinya(Bloco minya) {
        List<ItemBloco> itens = minya.itens();
        int vistos = 0;
        for (int posicao = 0; posicao < itens.size(); posicao++) {
            if (!(itens.get(posicao) instanceof InicioSerial inicio)) {
                continue;
            }
            if (vistos > 0) {
                this.relator.reportar(inicio, "minya_lambë repetido: só um é permitido");
            } else if (posicao > 0) {
                this.relator.reportar(inicio, "minya_lambë deve ser o primeiro item de minya");
            }
            vistos++;
        }
    }
}
