package br.edu.iff.telerin.semantica.recursos;

import static java.util.Objects.requireNonNull;

import br.edu.iff.telerin.ast.Bloco;
import br.edu.iff.telerin.ast.EscritaRecurso;
import br.edu.iff.telerin.ast.Espera;
import br.edu.iff.telerin.ast.Impressao;
import br.edu.iff.telerin.ast.No;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipo.TipoRecurso;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import br.edu.iff.telerin.semantica.tipo.Vetor;
import br.edu.iff.telerin.semantica.tipos.VerificadorTipos.Sessao;
import java.util.List;

// O valor dos comandos de hardware e de saída que são desta passada (seções 10.4, 19 e 22.5):
//   ela car_duimë valor han r   exige duimë_dammë     ela pet_min valor   exige canat_min
//   ela car_duinë valor han r   exige canat_min       ela lúmë_dammë valor   exige lúmë
//   ela pet / pet_lanca valor   aceita o que a seção 22.5 manda imprimir (veja imprimivel)
// Cada valor é tipado uma única vez, aqui, com a sessão: Sessao.exigir leva o tipo esperado como
// contexto do numeral (65 em pet_min nasce canat_min) e reporta "Tipos incompatíveis", faixa e
// "Duração inválida". Valor que já é ERRO não gera segunda mensagem.
final class RegrasDeValores {

    private final Sessao sessao;
    private final Relator relator;

    RegrasDeValores(Sessao sessao, Relator relator) {
        this.sessao = requireNonNull(sessao, "sessao");
        this.relator = requireNonNull(relator, "relator");
    }

    void verificar(List<Bloco> corpos) {
        corpos.forEach(corpo -> Percurso.nos(corpo).forEach(this::verificarNo));
    }

    private void verificarNo(No no) {
        if (no instanceof EscritaRecurso escrita) {
            TipoSemantico esperado = escrita.modo() == EscritaRecurso.Modo.DIGITAL
                    ? Basico.NIVEL
                    : TipoInteiro.CANAT_MIN;
            this.sessao.exigir(escrita.valor(), esperado);
        } else if (no instanceof Espera espera) {
            this.sessao.exigir(espera.duracao(), Basico.DURACAO);
        } else if (no instanceof Impressao impressao) {
            this.verificarImpressao(impressao);
        }
    }

    private void verificarImpressao(Impressao impressao) {
        if (impressao.modo() == Impressao.Modo.ESCREVE_BYTE) {
            this.sessao.exigir(impressao.valor(), TipoInteiro.CANAT_MIN);
            return;
        }
        TipoSemantico tipo = this.sessao.tipoDe(impressao.valor());
        if (!tipo.erro() && !imprimivel(tipo)) {
            this.relator.reportar(impressao.valor(), "Tipo não imprimível: " + tipo);
        }
    }

    // Seção 22.5: pet e pet_lanca imprimem inteiros, texto, lógicos, níveis, durações (em
    // milissegundos) e duinë. Não se imprimem instantes, vetores, recursos, opcionais nem valores
    // sem resultado (procedimento).
    private static boolean imprimivel(TipoSemantico tipo) {
        return switch (tipo) {
            case TipoInteiro inteiro -> true;
            case Vetor vetor -> false;
            case TipoRecurso recurso -> false;
            case Basico basico -> switch (basico) {
                case REAL, LOGICO, NIVEL, TEXTO, DURACAO -> true;
                case INSTANTE, OPCIONAL, VAZIO, NUMERAL, ERRO -> false;
            };
        };
    }
}
