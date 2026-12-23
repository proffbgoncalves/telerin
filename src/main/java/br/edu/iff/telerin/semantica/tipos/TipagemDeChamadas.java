package br.edu.iff.telerin.semantica.tipos;

import br.edu.iff.telerin.ast.Chamada;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.semantica.simbolo.Simbolo;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.TipoRecurso;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import br.edu.iff.telerin.semantica.tipos.VerificadorTipos.Sessao;
import java.util.List;

// Chamada de função ou procedimento (seção 18.2): aridade, tipo de cada argumento e procedimento
// usado como valor. O argumento de um parâmetro de recurso é conferido na passada de recursos.
final class TipagemDeChamadas {

    private final Sessao sessao;

    TipagemDeChamadas(Sessao sessao) {
        this.sessao = sessao;
    }

    // Dentro de expressão: precisa produzir valor.
    TipoSemantico emExpressao(Chamada chamada) {
        TipoSemantico tipo = this.comoComando(chamada);
        if (tipo == Basico.VAZIO) {
            return this.sessao.erro(chamada, "Procedimento " + chamada.funcao().texto() + " não produz valor");
        }
        return tipo;
    }

    // Depois de 'ela': serve a procedimento e a função, cujo resultado é descartado (18.2.2).
    // Argumento errado não muda o tipo do resultado; quem usa a chamada segue conferindo.
    TipoSemantico comoComando(Chamada chamada) {
        Simbolo rotina = this.sessao.simboloDe(chamada.funcao());
        if (!rotina.chamavel()) {
            // a passada de nomes já rejeita isto, com a mesma mensagem; é só uma salvaguarda
            chamada.argumentos().forEach(this.sessao::tipoDe);
            return this.sessao.erro(chamada.funcao(), "Categoria inadequada para chamada: " + rotina.nome());
        }
        List<Simbolo> parametros = rotina.parametros();
        List<Expressao> argumentos = chamada.argumentos();
        if (argumentos.size() != parametros.size()) {
            this.sessao.reportar(chamada, "Chamada de " + rotina.nome() + " espera " + parametros.size()
                    + " argumento(s), recebeu " + argumentos.size());
        }
        for (int i = 0; i < argumentos.size(); i++) {
            if (i < parametros.size()) {
                this.argumento(argumentos.get(i), parametros.get(i).tipo());
            } else {
                this.sessao.tipoDe(argumentos.get(i));
            }
        }
        return rotina.tipo();
    }

    private void argumento(Expressao argumento, TipoSemantico parametro) {
        if (parametro instanceof TipoRecurso) {
            this.sessao.tipoDe(argumento);
        } else {
            this.sessao.exigir(argumento, parametro);
        }
    }
}
