package br.edu.iff.telerin.semantica.nomes;

import static java.util.Objects.requireNonNull;

import br.edu.iff.telerin.ast.Constante;
import br.edu.iff.telerin.ast.Declaracao;
import br.edu.iff.telerin.ast.Funcao;
import br.edu.iff.telerin.ast.Identificador;
import br.edu.iff.telerin.ast.No;
import br.edu.iff.telerin.ast.Parametro;
import br.edu.iff.telerin.ast.Programa;
import br.edu.iff.telerin.ast.Recurso;
import br.edu.iff.telerin.ast.Variavel;
import br.edu.iff.telerin.semantica.Diagnostico;
import br.edu.iff.telerin.semantica.escopo.Escopo;
import br.edu.iff.telerin.semantica.nomes.ConversorDeTipos.Uso;
import br.edu.iff.telerin.semantica.simbolo.Simbolo;
import br.edu.iff.telerin.semantica.simbolo.Simbolo.Categoria;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.TipoRecurso;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

// Primeira passada: dá nome a tudo. Aqui ficam o espaço de nomes global (recursos, globais e
// funções, que dividem o mesmo espaço) e as assinaturas, coletadas antes de qualquer corpo.
// Parâmetros ganham símbolo aqui, junto da assinatura; duplicata e sombreamento de parâmetro
// são decididos quando o corpo declara esses símbolos no escopo da função.
public final class ResolvedorNomes {

    private ResolvedorNomes() {
    }

    public static ResultadoNomes resolver(Programa programa) {
        requireNonNull(programa, "programa");
        return new Sessao().resolver(programa);
    }

    // O estado de uma execução fica aqui, para o resolvedor poder ser reaproveitado sem risco.
    private static final class Sessao {

        private final Escopo global = Escopo.global();
        private final Map<No, Simbolo> vinculos = new IdentityHashMap<>();
        private final List<Diagnostico> problemas = new ArrayList<>();
        private final ConversorDeTipos conversor = new ConversorDeTipos(this.problemas::add);

        ResultadoNomes resolver(Programa programa) {
            programa.recursos().forEach(this::declararRecurso);
            programa.globais().forEach(this::declararGlobal);
            programa.funcoes().forEach(this::declararFuncao);
            return new ResultadoNomes(this.vinculos, this.problemas, this.global.simbolos());
        }

        private void declararRecurso(Recurso recurso) {
            TipoSemantico tipo = new TipoRecurso(ConversorDeTipos.capacidade(recurso.tipo().base()));
            this.declararGlobalmente(recurso, recurso.nome(),
                    new Simbolo(recurso.nome().texto(), Categoria.RECURSO, tipo, recurso));
        }

        private void declararGlobal(Declaracao global) {
            switch (global) {
                case Constante constante -> this.declararConstante(constante);
                case Variavel variavel -> this.declararVariavelGlobal(variavel);
            }
        }

        private void declararConstante(Constante constante) {
            TipoSemantico tipo = this.conversor.converter(constante.tipo(), Uso.CONSTANTE);
            this.declararGlobalmente(constante, constante.nome(),
                    new Simbolo(constante.nome().texto(), Categoria.CONSTANTE, tipo, constante));
        }

        private void declararVariavelGlobal(Variavel variavel) {
            TipoSemantico tipo = this.conversor.converter(variavel.tipo(), Uso.VARIAVEL_GLOBAL);
            this.conferirInicializadorGlobal(variavel, tipo);
            this.declararGlobalmente(variavel, variavel.nome(),
                    new Simbolo(variavel.nome().texto(), Categoria.VARIAVEL, tipo, variavel));
        }

        // Global com valor inicial constante, exceto o instante, que nasce sem valor e recebe
        // a primeira atribuição em minya (seção 22.2).
        private void conferirInicializadorGlobal(Variavel variavel, TipoSemantico tipo) {
            if (tipo.erro()) {
                return;
            }
            String nome = variavel.nome().texto();
            if (tipo == Basico.INSTANTE && variavel.inicializador().isPresent()) {
                this.reportar(variavel.nome(), "Instante global não admite inicializador: " + nome);
            } else if (tipo != Basico.INSTANTE && variavel.inicializador().isEmpty()) {
                this.reportar(variavel.nome(), "Variável global exige inicializador: " + nome);
            }
        }

        private void declararFuncao(Funcao funcao) {
            TipoSemantico retorno = this.conversor.converter(funcao.retorno(), Uso.RETORNO);
            List<Simbolo> parametros = funcao.parametros().stream().map(this::simboloDoParametro).toList();
            Categoria categoria = retorno == Basico.VAZIO ? Categoria.PROCEDIMENTO : Categoria.FUNCAO;
            this.declararGlobalmente(funcao, funcao.nome(),
                    new Simbolo(funcao.nome().texto(), categoria, retorno, parametros, funcao));
        }

        private Simbolo simboloDoParametro(Parametro parametro) {
            TipoSemantico tipo = this.conversor.converter(parametro.tipo(), Uso.PARAMETRO);
            Categoria categoria = tipo instanceof TipoRecurso ? Categoria.PARAMETRO_RECURSO : Categoria.PARAMETRO;
            this.conferirNome(parametro.nome());
            Simbolo simbolo = new Simbolo(parametro.nome().texto(), categoria, tipo, parametro);
            this.vinculos.put(parametro, simbolo);
            return simbolo;
        }

        // Registra o símbolo da declaração; se o nome já existe no espaço global, o primeiro
        // vale e este fica sem escopo, mas continua ligado à sua declaração para o corpo ser
        // analisado normalmente.
        private void declararGlobalmente(No declaracao, Identificador nome, Simbolo simbolo) {
            this.conferirNome(nome);
            if (!this.global.declarar(simbolo)) {
                this.reportar(nome, "Declaração global duplicada: " + nome.texto());
            }
            this.vinculos.put(declaracao, simbolo);
        }

        private void conferirNome(Identificador nome) {
            RegrasDeNomes.verificar(nome).ifPresent(this.problemas::add);
        }

        private void reportar(No no, String mensagem) {
            this.problemas.add(new Diagnostico(no.posicao(), mensagem));
        }
    }
}
