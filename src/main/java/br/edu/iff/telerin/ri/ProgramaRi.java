package br.edu.iff.telerin.ri;

import static java.util.Objects.requireNonNull;

import br.edu.iff.telerin.ast.Pino;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import java.util.List;
import java.util.Optional;

// O programa pronto para gerar código: nomes resolvidos, tipos exatos, constantes calculadas e a
// ordem de avaliação explícita. As listas seguem a ordem do fonte.
public record ProgramaRi(List<Recurso> recursos, List<Global> globais, List<Funcao> funcoes,
                         List<Instrucao> minya, List<Instrucao> vola) {

    public ProgramaRi {
        recursos = List.copyOf(recursos);
        globais = List.copyOf(globais);
        funcoes = List.copyOf(funcoes);
        minya = List.copyOf(minya);
        vola = List.copyOf(vola);
    }

    // 'numero' é o escrito em leper(n) ou leper_duinë(n).
    public record Recurso(Variavel variavel, Pino.Tipo pino, int numero, Optional<Valor> inicial) {

        public Recurso {
            requireNonNull(variavel, "variavel");
            requireNonNull(pino, "pino");
            requireNonNull(inicial, "inicial");
        }
    }

    // Variável ou constante global. Só o instante global nasce sem valor.
    public record Global(Variavel variavel, Optional<Valor> valor) {

        public Global {
            requireNonNull(variavel, "variavel");
            requireNonNull(valor, "valor");
        }
    }

    public record Funcao(String nome, TipoSemantico retorno, List<Variavel> parametros, List<Instrucao> corpo) {

        public Funcao {
            requireNonNull(nome, "nome");
            requireNonNull(retorno, "retorno");
            parametros = List.copyOf(parametros);
            corpo = List.copyOf(corpo);
        }
    }
}
