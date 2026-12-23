package br.edu.iff.telerin.semantica.recursos;

import static java.util.Objects.requireNonNull;

import br.edu.iff.telerin.ast.Bloco;
import br.edu.iff.telerin.ast.Programa;
import br.edu.iff.telerin.semantica.nomes.ResultadoNomes;
import br.edu.iff.telerin.semantica.tipos.VerificadorTipos.Sessao;
import java.util.List;

// Regras de hardware do Telerin (seções 10.2, 18.2.6, 19, 22.2 e 22.5): recursos e pinos do Mega,
// serial, capacidade das operações sobre recurso, valor dos comandos de hardware e de saída, e
// instantes globais adiados.
//
// Usa os vínculos da passada de nomes. Nas regras de capacidade e de instante, um nome sem vínculo
// é ignorado; nos valores tipados pela sessão (RegrasDePino e RegrasDeValores), um nome sem vínculo
// é bug de quem montou a AST e a sessão lança IllegalStateException.
// Os tipos vêm da sessão da passada de tipos, que quem chama cria uma por programa (e já rodou
// verificarGlobais): este verificador tipa só os valores iniciais de recurso e o valor de
// car_duimë, car_duinë, pet, pet_lanca, pet_min e lúmë_dammë, cada um uma única vez. As mensagens
// de tipo, faixa e duração desses valores ficam na sessão (sessao.resultado().problemas()); as
// regras de hardware ficam em ResultadoRecursos. Quem integra junta as duas listas.
// Sem estado entre chamadas: pode ser reaproveitado.
public final class VerificadorRecursos {

    public ResultadoRecursos verificar(Programa programa, ResultadoNomes nomes, Sessao sessao) {
        requireNonNull(programa, "programa");
        requireNonNull(nomes, "nomes");
        requireNonNull(sessao, "sessao");
        Relator relator = new Relator();
        boolean usaSerial = RegrasDeSerial.usaSerial(programa);
        List<Bloco> corpos = Percurso.corpos(programa);
        new RegrasDePino(sessao, relator).verificar(programa.recursos(), usaSerial);
        new RegrasDeSerial(relator).verificar(programa, usaSerial);
        new RegrasDeCapacidade(nomes, relator).verificar(corpos);
        new RegrasDeValores(sessao, relator).verificar(corpos);
        new RegrasDeInstante(nomes, relator).verificar(programa);
        return new ResultadoRecursos(relator.problemas());
    }
}
