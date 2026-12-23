package br.edu.iff.telerin.semantica.nomes;

import static java.util.Objects.requireNonNull;

import br.edu.iff.telerin.ast.*;
import br.edu.iff.telerin.semantica.Diagnostico;
import br.edu.iff.telerin.semantica.escopo.Escopo;
import br.edu.iff.telerin.semantica.nomes.ConversorDeTipos.Uso;
import br.edu.iff.telerin.semantica.simbolo.Simbolo;
import br.edu.iff.telerin.semantica.simbolo.Simbolo.Categoria;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipo.TipoRecurso;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

// A passada de nomes completa: roda o ResolvedorNomes (espaço global e assinaturas) e depois
// percorre inicializadores globais e corpos, criando os escopos de bloco e ligando cada uso ao
// seu símbolo. Os switches são exaustivos sobre as interfaces seladas, sem default.
//
// O valor inicial dos recursos de hauda não passa por aqui: ele não admite nome nenhum
// (seção 22.2) e a passada de recursos já o rejeita com uma mensagem mais precisa.
public final class ResolvedorCorpos {

    private ResolvedorCorpos() {
    }

    public static ResultadoNomes resolver(Programa programa) {
        requireNonNull(programa, "programa");
        return new Sessao(ResolvedorNomes.resolver(programa)).resolver(programa);
    }

    private static final class Sessao {

        private final ResultadoNomes globais;
        private final Map<No, Simbolo> vinculos;
        private final List<Diagnostico> problemas;
        private final ConversorDeTipos conversor;

        Sessao(ResultadoNomes globais) {
            this.globais = globais;
            this.vinculos = new IdentityHashMap<>(globais.vinculos());
            this.problemas = new ArrayList<>(globais.problemas());
            this.conversor = new ConversorDeTipos(this.problemas::add);
        }

        ResultadoNomes resolver(Programa programa) {
            this.inicializadoresGlobais(programa);
            Escopo global = Escopo.global();
            this.globais.simbolosGlobais().forEach(global::declarar);
            programa.funcoes().forEach(funcao -> this.funcao(funcao, global.filho()));
            this.itens(programa.minya(), global.filho());
            this.itens(programa.vola(), global.filho());
            return new ResultadoNomes(this.vinculos, this.problemas, this.globais.simbolosGlobais());
        }

        // ---- inicializadores globais ----

        // Uma global só enxerga o que veio antes dela no arquivo; por isso o escopo cresce aqui.
        private void inicializadoresGlobais(Programa programa) {
            Escopo anteriores = Escopo.global();
            programa.recursos().forEach(recurso -> anteriores.declarar(this.vinculos.get(recurso)));
            for (Declaracao global : programa.globais()) {
                Optional<Expressao> valor = switch (global) {
                    case Constante constante -> Optional.of(constante.valor());
                    case Variavel variavel -> variavel.inicializador();
                };
                valor.ifPresent(expressao -> this.expressao(expressao, anteriores, true));
                anteriores.declarar(this.vinculos.get(global));
            }
        }

        // ---- funções e blocos ----

        // Parâmetros e o bloco externo da função dividem um escopo (seção 22.2). Os símbolos dos
        // parâmetros já existem, criados com a assinatura.
        private void funcao(Funcao funcao, Escopo escopo) {
            for (Parametro parametro : funcao.parametros()) {
                this.declarar(parametro.nome(), this.vinculos.get(parametro), escopo);
            }
            this.itens(funcao.corpo(), escopo);
        }

        private void bloco(Bloco bloco, Escopo externo) {
            this.itens(bloco, externo.filho());
        }

        // Os itens num escopo que quem chama já abriu.
        private void itens(Bloco bloco, Escopo escopo) {
            bloco.itens().forEach(item -> this.item(item, escopo));
        }

        private void item(ItemBloco item, Escopo escopo) {
            switch (item) {
                case Variavel variavel -> this.variavel(variavel, escopo);
                case Constante constante -> this.constante(constante, escopo);
                case Atribuicao atribuicao -> {
                    this.alvo(atribuicao.alvo(), escopo);
                    this.expressao(atribuicao.valor(), escopo);
                }
                case ComandoChamada comando -> this.expressao(comando.chamada(), escopo);
                case Impressao impressao -> this.expressao(impressao.valor(), escopo);
                case Espera espera -> this.expressao(espera.duracao(), escopo);
                case EscritaRecurso escrita -> {
                    this.expressao(escrita.valor(), escopo);
                    this.vincular(escrita.recurso(), escopo, Simbolo::recurso, "recurso");
                }
                case InicioSerial inicio -> { }
                case Interrupcao interrupcao -> { }
                case Continuacao continuacao -> { }
                case Retorno retorno -> retorno.valor().ifPresent(valor -> this.expressao(valor, escopo));
                case Condicional condicional -> this.condicional(condicional, escopo);
                case Selecao selecao -> this.selecao(selecao, escopo);
                case Enquanto enquanto -> {
                    this.expressao(enquanto.condicao(), escopo);
                    this.bloco(enquanto.corpo(), escopo);
                }
                case Para para -> this.para(para, escopo.filho());
                case Faca faca -> {
                    this.bloco(faca.corpo(), escopo);
                    this.expressao(faca.condicao(), escopo);
                }
                case Contado contado -> {
                    this.expressao(contado.contagem(), escopo);
                    this.bloco(contado.corpo(), escopo);
                }
            }
        }

        // O nome do 'han' é uma constante canat_min que só existe no primeiro bloco (seção 22.4).
        private void condicional(Condicional condicional, Escopo escopo) {
            this.expressao(condicional.condicao(), escopo);
            Escopo entao = escopo.filho();
            condicional.vinculo().ifPresent(nome -> {
                RegrasDeNomes.verificar(nome).ifPresent(this.problemas::add);
                Simbolo simbolo = new Simbolo(nome.texto(), Categoria.CONSTANTE, TipoInteiro.CANAT_MIN, nome);
                this.vinculos.put(nome, simbolo);
                this.declarar(nome, simbolo, entao);
            });
            this.itens(condicional.entao(), entao);
            condicional.senao().ifPresent(bloco -> this.bloco(bloco, escopo));
        }

        private void selecao(Selecao selecao, Escopo escopo) {
            this.expressao(selecao.seletor(), escopo);
            for (Caso caso : selecao.casos()) {
                this.expressao(caso.valor(), escopo);
                this.bloco(caso.corpo(), escopo);
            }
            selecao.padrao().ifPresent(bloco -> this.bloco(bloco, escopo));
        }

        // 'escopo' é só do laço: cobre condição, atualização e corpo e some depois dele (22.6).
        private void para(Para para, Escopo escopo) {
            para.inicio().ifPresent(inicio -> {
                switch (inicio) {
                    case Variavel variavel -> this.variavel(variavel, escopo);
                    case ComandoSimples comando -> this.item(comando, escopo);
                }
            });
            para.condicao().ifPresent(condicao -> this.expressao(condicao, escopo));
            para.atualizacao().ifPresent(comando -> this.item(comando, escopo));
            this.bloco(para.corpo(), escopo);
        }

        // ---- declarações locais ----

        // O inicializador vem antes da declaração: 'canat x = x;' não enxerga o próprio x.
        private void variavel(Variavel variavel, Escopo escopo) {
            variavel.inicializador().ifPresent(valor -> this.expressao(valor, escopo));
            this.declararLocal(variavel, Categoria.VARIAVEL, Uso.VARIAVEL_LOCAL, escopo);
        }

        private void constante(Constante constante, Escopo escopo) {
            this.expressao(constante.valor(), escopo);
            this.declararLocal(constante, Categoria.CONSTANTE, Uso.CONSTANTE, escopo);
        }

        // Tipo inválido vira ERRO, mas o nome é declarado: os usos dele não viram novos erros.
        private void declararLocal(Declaracao declaracao, Categoria categoria, Uso uso, Escopo escopo) {
            RegrasDeNomes.verificar(declaracao.nome()).ifPresent(this.problemas::add);
            Simbolo simbolo = new Simbolo(declaracao.nome().texto(), categoria,
                    this.conversor.converter(declaracao.tipo(), uso), declaracao);
            this.vinculos.put(declaracao, simbolo);
            this.declarar(declaracao.nome(), simbolo, escopo);
        }

        private void declarar(Identificador nome, Simbolo simbolo, Escopo escopo) {
            if (escopo.local(nome.texto()).isPresent()) {
                this.reportar(nome, "Declaração duplicada: " + nome.texto());
                return;
            }
            if (escopo.visivel(nome.texto())) {
                this.reportar(nome, "Sombreamento proibido: " + nome.texto());
            }
            escopo.declarar(simbolo);
        }

        // ---- usos ----

        // Só liga a raiz: se ela pode receber valor é decisão da passada de comandos.
        private void alvo(Alvo alvo, Escopo escopo) {
            switch (alvo) {
                case Nome nome -> this.vincular(nome, escopo);
                case AcessoVetor acesso -> {
                    this.vincular(acesso.vetor(), escopo);
                    this.expressao(acesso.indice(), escopo);
                }
            }
        }

        private void expressao(Expressao expressao, Escopo escopo) {
            this.expressao(expressao, escopo, false);
        }

        // 'global': dentro de inicializador global, onde chamada é proibida (seção 22.2).
        private void expressao(Expressao expressao, Escopo escopo, boolean global) {
            switch (expressao) {
                case Literal literal -> { }
                case Duracao duracao -> { }
                case Nome nome -> this.valor(nome, escopo);
                case AcessoVetor acesso -> {
                    this.valor(acesso.vetor(), escopo);
                    this.expressao(acesso.indice(), escopo, global);
                }
                case Unaria unaria -> this.expressao(unaria.operando(), escopo, global);
                case Binaria binaria -> {
                    this.expressao(binaria.esquerda(), escopo, global);
                    this.expressao(binaria.direita(), escopo, global);
                }
                case Conversao conversao -> this.expressao(conversao.operando(), escopo, global);
                case OperacaoBits bits -> {
                    this.expressao(bits.primeiro(), escopo, global);
                    bits.segundo().ifPresent(segundo -> this.expressao(segundo, escopo, global));
                }
                case ListaVetor lista ->
                        lista.elementos().forEach(elemento -> this.expressao(elemento, escopo, global));
                case Leitura leitura ->
                        leitura.recurso().ifPresent(nome -> this.vincular(nome, escopo, Simbolo::recurso, "recurso"));
                case Chamada chamada -> {
                    if (global) {
                        this.reportar(chamada, "Chamada proibida em inicializador global: " + chamada.funcao().texto());
                    } else {
                        this.chamada(chamada, escopo);
                    }
                }
            }
        }

        private void chamada(Chamada chamada, Escopo escopo) {
            List<Simbolo> parametros = this.vincular(chamada.funcao(), escopo, Simbolo::chamavel, "chamada")
                    .map(Simbolo::parametros)
                    .orElse(List.of());
            List<Expressao> argumentos = chamada.argumentos();
            for (int i = 0; i < argumentos.size(); i++) {
                Optional<Simbolo> parametro = i < parametros.size() ? Optional.of(parametros.get(i)) : Optional.empty();
                this.argumento(argumentos.get(i), parametro, escopo);
            }
        }

        // O nome de um recurso só vale como argumento de parâmetro de capacidade. Sem parâmetro
        // correspondente (função não resolvida ou argumento a mais), a categoria não é cobrada.
        private void argumento(Expressao argumento, Optional<Simbolo> parametro, Escopo escopo) {
            if (!(argumento instanceof Nome nome)) {
                this.expressao(argumento, escopo);
            } else if (parametro.isEmpty()) {
                this.vincular(nome, escopo);
            } else if (parametro.get().tipo() instanceof TipoRecurso) {
                this.vincular(nome, escopo, Simbolo::recurso, "recurso");
            } else {
                this.valor(nome, escopo);
            }
        }

        private void valor(Nome nome, Escopo escopo) {
            this.vincular(nome, escopo, Simbolo::valor, "valor");
        }

        // Liga o uso ao símbolo e confere se a categoria serve àquele lugar.
        private Optional<Simbolo> vincular(Nome nome, Escopo escopo, Predicate<Simbolo> serve, String papel) {
            Optional<Simbolo> simbolo = this.vincular(nome, escopo);
            if (simbolo.isPresent() && !serve.test(simbolo.get())) {
                this.reportar(nome, "Categoria inadequada para " + papel + ": " + nome.texto());
                return Optional.empty();
            }
            return simbolo;
        }

        private Optional<Simbolo> vincular(Nome nome, Escopo escopo) {
            Optional<Simbolo> simbolo = escopo.resolver(nome.texto());
            if (simbolo.isEmpty()) {
                this.reportar(nome, "Não foi declarado: " + nome.texto());
            } else {
                this.vinculos.put(nome, simbolo.get());
            }
            return simbolo;
        }

        private void reportar(No no, String mensagem) {
            this.problemas.add(new Diagnostico(no.posicao(), mensagem));
        }
    }
}
