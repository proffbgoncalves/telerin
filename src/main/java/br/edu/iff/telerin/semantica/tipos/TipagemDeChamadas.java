package br.edu.iff.telerin.semantica.tipos;

import br.edu.iff.telerin.ast.Chamada;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.semantica.simbolo.Simbolo;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import br.edu.iff.telerin.semantica.tipos.VerificadorTipos.Sessao;
import java.util.List;

// Chamada dentro de expressão. Versão mínima: só o que a tipagem de expressões precisa, o
// contexto do parâmetro para os argumentos numerais e o tipo do resultado.
//
// Fica para a issue #20 (chamadas): aridade ("Chamada de f espera N argumento(s), recebeu M"),
// tipo exato de cada argumento (Sessao.exigir com o tipo do parâmetro), procedimento em
// expressão ("Procedimento f não produz valor") e regras dos parâmetros de recurso.
//
// A #20 deve reportar a aridade e o procedimento em expressão AQUI, dentro de chamada(), e
// devolver ERRO dali: se a verificação ficar no chamador, o procedimento usado como valor (e34)
// sai com duas mensagens (a daqui mais a de tipos incompatíveis do contexto).
final class TipagemDeChamadas {

    private final Sessao sessao;

    TipagemDeChamadas(Sessao sessao) {
        this.sessao = sessao;
    }

    TipoSemantico chamada(Chamada chamada) {
        Simbolo rotina = this.sessao.simboloDe(chamada.funcao());
        List<Simbolo> parametros = rotina.chamavel() ? rotina.parametros() : List.of();
        List<Expressao> argumentos = chamada.argumentos();
        for (int i = 0; i < argumentos.size(); i++) {
            // argumento além da assinatura é erro de aridade (issue #20): aqui só é tipado
            Contexto contexto = i < parametros.size()
                    ? Contexto.de(parametros.get(i).tipo())
                    : Contexto.SEM_CONTEXTO;
            this.sessao.tipoDe(argumentos.get(i), contexto);
        }
        if (!rotina.chamavel()) {
            // a passada de nomes já rejeita isto, com a mesma mensagem; é só uma salvaguarda
            return this.sessao.erro(chamada.funcao(), "Categoria inadequada para chamada: " + rotina.nome());
        }
        return rotina.tipo();
    }
}
