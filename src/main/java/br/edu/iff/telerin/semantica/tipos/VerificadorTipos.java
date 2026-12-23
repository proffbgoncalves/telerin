package br.edu.iff.telerin.semantica.tipos;

import static java.util.Objects.requireNonNull;

import br.edu.iff.telerin.ast.AcessoVetor;
import br.edu.iff.telerin.ast.Chamada;
import br.edu.iff.telerin.ast.Constante;
import br.edu.iff.telerin.ast.Conversao;
import br.edu.iff.telerin.ast.Declaracao;
import br.edu.iff.telerin.ast.Duracao;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.ast.Identificador;
import br.edu.iff.telerin.ast.Leitura;
import br.edu.iff.telerin.ast.ListaVetor;
import br.edu.iff.telerin.ast.Literal;
import br.edu.iff.telerin.ast.Nome;
import br.edu.iff.telerin.ast.No;
import br.edu.iff.telerin.ast.OperacaoBits;
import br.edu.iff.telerin.ast.Posicao;
import br.edu.iff.telerin.ast.Binaria;
import br.edu.iff.telerin.ast.Programa;
import br.edu.iff.telerin.ast.Unaria;
import br.edu.iff.telerin.ast.Variavel;
import br.edu.iff.telerin.semantica.Diagnostico;
import br.edu.iff.telerin.semantica.constantes.Avaliacao;
import br.edu.iff.telerin.semantica.constantes.AvaliadorConstante;
import br.edu.iff.telerin.semantica.constantes.ValorConstante;
import br.edu.iff.telerin.semantica.constantes.ValoresConstantes;
import br.edu.iff.telerin.semantica.nomes.ConversorDeTipos;
import br.edu.iff.telerin.semantica.nomes.ResultadoNomes;
import br.edu.iff.telerin.semantica.simbolo.Simbolo;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Segunda passada: dá tipo a cada expressão, sem promoção entre tipos (seção 22.3), e calcula
 * as expressões constantes na largura e no sinal exatos, conferindo a faixa de cada operação.
 * Só roda sobre uma passada de nomes sem erros e usa os vínculos dela: nunca procura um nome
 * de novo. Classe sem estado; o estado de uma execução fica numa {@link Sessao}.
 *
 * <h2>Pontos de entrada</h2>
 * <ul>
 *   <li>{@link #verificar(Programa, ResultadoNomes)}: o que não depende de comandos, isto é, os
 *       inicializadores das constantes e das variáveis globais (devem ser constantes, seção
 *       22.2). Devolve o {@link ResultadoTipos}. Serve a quem só quer esse resultado.</li>
 *   <li>{@link #sessao(ResultadoNomes)}: a sessão, para quem precisa tipar expressões soltas
 *       (os testes) ou percorrer corpos e comandos.</li>
 * </ul>
 *
 * <h2>Corpos, comandos e retornos ({@link VerificadorComandos})</h2>
 * Um percurso de comandos cria UMA sessão para o programa, tipa cada expressão por ela e
 * devolve {@code sessao.resultado()}; os tipos e as mensagens ficam no mesmo lugar:
 * <pre>
 * Sessao sessao = VerificadorTipos.sessao(nomes);
 * sessao.verificarGlobais(programa);                       // uma única vez, nesta sessão
 * sessao.verificarConstante(constanteLocal);               // glanna dentro de corpo, ANTES dos usos
 * TipoSemantico t = sessao.exigir(inicializador, tipo);    // declaração, atribuição, retorno
 * sessao.tipoDe(expressao, Contexto.de(tipoEsperado));     // o ponto ÚNICO de tipagem
 * sessao.reportar(no, "Condição deve ser né_lambë: ...");  // erros de comando
 * </pre>
 *
 * <h2>Regras de contrato</h2>
 * <ul>
 *   <li><b>Uma sessão por programa.</b> As constantes globais (valor de cada uma) ficam na
 *       sessão. Quem chama {@code verificar(...)} e depois {@code sessao(nomes)} recebe uma sessão
 *       sem elas: as referências a constantes globais deixam de ter valor. Use
 *       {@code sessao(nomes)} e {@code sessao.verificarGlobais(programa)} uma única vez e reutilize
 *       a mesma sessão em todo o percurso.</li>
 *   <li><b>O primeiro contexto vence.</b> {@code tipoDe(expressao, contexto)} tipa a expressão uma
 *       única vez, grava o tipo (e o valor, se constante) e devolve o tipo; repetir a chamada
 *       com o mesmo nó devolve o que foi gravado, mesmo que o contexto seja outro, e não repete
 *       mensagens. Exemplo: {@code tipoDe(num)} e depois {@code exigir(num, canat_min)} dá
 *       "Tipos incompatíveis: esperado canat_min recebido canat", porque o numeral já virou
 *       {@code canat}. Quem tipa um nó deve chamar {@code exigir} (ou {@code tipoDe} com o
 *       contexto certo) NA PRIMEIRA vez.</li>
 *   <li>Erro reportado devolve {@code Basico.ERRO}, e quem recebe {@code ERRO} o repassa sem nova
 *       mensagem.</li>
 *   <li>O {@link Contexto} só orienta numerais e listas; a compatibilidade com o destino é
 *       {@code exigir}/{@code compativel} ("Tipos incompatíveis: esperado X recebido Y").</li>
 *   <li><b>Nome sem vínculo</b> (a AST não é a da passada de nomes, ou ela não percorreu o nó)
 *       lança {@code IllegalStateException}: é bug de quem monta a AST, não diagnóstico. Uma
 *       {@code Sessao} só serve para a AST cujos vínculos estão no {@code ResultadoNomes} dado
 *       (os nós são comparados por identidade).</li>
 *   <li><b>Constantes locais:</b> {@code verificarConstante} vem antes de qualquer expressão que
 *       as use; é ele que guarda o valor para as referências seguintes. Constantes globais
 *       seguem a ordem do arquivo em {@code verificarGlobais}.</li>
 *   <li><b>Chamadas:</b> {@code tipoDe} trata a chamada dentro de expressão, que precisa produzir
 *       valor; a chamada depois de {@code ela} usa {@link Sessao#chamadaComoComando(Chamada)}.</li>
 *   <li><b>Valores tipados pela #19:</b> o valor de {@code Impressao}, {@code EscritaRecurso},
 *       {@code Espera} e {@code InicioSerial}, o valor inicial dos {@code Recurso} e
 *       {@code Leitura.recurso} são tipados pela issue #19; a #20 não deve tipá-los (nem
 *       repetir as mensagens).</li>
 *   <li><b>Profundidade:</b> a tipagem é recursiva. Cadeias de operadores de algumas centenas de
 *       operandos (600 é testado) passam; por volta de 900 níveis aninhados o
 *       {@code StackOverflowError} da JVM pode aparecer.</li>
 * </ul>
 */
public final class VerificadorTipos {

    private VerificadorTipos() {
    }

    /**
     * Tipa os inicializadores globais numa sessão própria, que se perde ao devolver o resultado:
     * quem vai tipar também corpos e comandos deve usar {@link #sessao(ResultadoNomes)} e
     * {@link Sessao#verificarGlobais(Programa)} (veja "Uma sessão por programa"). Recusa
     * {@code nomes} com erros ({@code IllegalStateException}).
     */
    public static ResultadoTipos verificar(Programa programa, ResultadoNomes nomes) {
        requireNonNull(programa, "programa");
        Sessao sessao = sessao(nomes);
        sessao.verificarGlobais(programa);
        return sessao.resultado();
    }

    /** Uma sessão nova. Recusa {@code nomes} com erros: a passada de tipos exige nomes resolvidos. */
    public static Sessao sessao(ResultadoNomes nomes) {
        requireNonNull(nomes, "nomes");
        if (!nomes.semErrosDeNomes()) {
            throw new IllegalStateException("A passada de tipos só roda depois de uma passada de nomes sem erros");
        }
        return new Sessao(nomes);
    }

    /** O estado de uma execução: tipos, valores constantes, limites dinâmicos e problemas. */
    public static final class Sessao implements ValoresConstantes {

        private final ResultadoNomes nomes;
        private final Map<Expressao, TipoSemantico> tipos = new IdentityHashMap<>();
        private final Map<Expressao, ValorConstante> valores = new IdentityHashMap<>();
        private final Set<AcessoVetor> limitesDinamicos = Collections.newSetFromMap(new IdentityHashMap<>());
        // valor de cada constante já verificada, para as referências a ela (Simbolo é por identidade)
        private final Map<Simbolo, ValorConstante> constantes = new HashMap<>();
        // constante com erro no inicializador: as referências a ela não repetem a mensagem
        private final Set<Simbolo> constantesInvalidas = new HashSet<>();
        private final List<Diagnostico> problemas = new ArrayList<>();
        private final ConversorDeTipos conversor = new ConversorDeTipos(this.problemas::add);
        private final TipagemDeOperadores operadores = new TipagemDeOperadores(this);
        private final TipagemDeConversoes conversoes = new TipagemDeConversoes(this);
        private final TipagemDeVetores vetores = new TipagemDeVetores(this);
        private final TipagemDeChamadas chamadas = new TipagemDeChamadas(this);

        private Sessao(ResultadoNomes nomes) {
            this.nomes = nomes;
        }

        // ---- tipagem ----

        public TipoSemantico tipoDe(Expressao expressao) {
            return this.tipoDe(expressao, Contexto.SEM_CONTEXTO);
        }

        /** O ponto único de tipagem: calcula, grava e devolve o tipo da expressão. */
        public TipoSemantico tipoDe(Expressao expressao, Contexto contexto) {
            requireNonNull(expressao, "expressao");
            requireNonNull(contexto, "contexto");
            TipoSemantico gravado = this.tipos.get(expressao);
            if (gravado != null) {
                return gravado;
            }
            TipoSemantico tipo = this.calcular(expressao, contexto);
            this.tipos.put(expressao, tipo);
            return tipo;
        }

        private TipoSemantico calcular(Expressao expressao, Contexto contexto) {
            return switch (expressao) {
                case Literal literal -> this.literal(literal, contexto);
                case Nome nome -> this.nome(nome);
                case AcessoVetor acesso -> this.vetores.acesso(acesso);
                case Unaria unaria -> this.operadores.unaria(unaria, contexto);
                case Binaria binaria -> this.operadores.binaria(binaria, contexto);
                case Conversao conversao -> this.conversoes.conversao(conversao);
                case OperacaoBits operacao -> this.conversoes.bits(operacao);
                case Duracao duracao -> this.concluir(duracao, Basico.DURACAO,
                        AvaliadorConstante.duracao(duracao.numerador().valor(), duracao.denominador().valor()));
                case Leitura leitura -> this.leitura(leitura);
                case ListaVetor lista -> this.vetores.lista(lista, contexto);
                case Chamada chamada -> this.chamadas.emExpressao(chamada);
            };
        }

        /** A chamada depois de 'ela': pode ser de procedimento, e o resultado de função é descartado. */
        public TipoSemantico chamadaComoComando(Chamada chamada) {
            requireNonNull(chamada, "chamada");
            TipoSemantico tipo = this.chamadas.comoComando(chamada);
            this.tipos.put(chamada, tipo);
            return tipo;
        }

        /**
         * Tipa a expressão com o tipo esperado como contexto e confere a compatibilidade: devolve
         * o tipo esperado, ou {@code ERRO} (com a mensagem, se ainda não houver) se não combinam.
         */
        public TipoSemantico exigir(Expressao expressao, TipoSemantico esperado) {
            requireNonNull(esperado, "esperado");
            TipoSemantico recebido = this.tipoDe(expressao, Contexto.de(esperado));
            return this.compativel(esperado, recebido, expressao) ? esperado : Basico.ERRO;
        }

        /**
         * Sem promoção: só tipos exatamente iguais combinam. Se um dos lados já é {@code ERRO}
         * devolve false sem mensagem; senão, tipos diferentes geram
         * "Tipos incompatíveis: esperado X recebido Y" na posição de {@code no}.
         */
        public boolean compativel(TipoSemantico esperado, TipoSemantico recebido, No no) {
            if (esperado.erro() || recebido.erro()) {
                return false;
            }
            if (esperado.equals(recebido)) {
                return true;
            }
            this.reportar(no, "Tipos incompatíveis: esperado " + esperado + " recebido " + recebido);
            return false;
        }

        // ---- constantes e declarações globais ----

        @Override
        public Optional<ValorConstante> valorConstante(Expressao expressao) {
            return Optional.ofNullable(this.valores.get(expressao));
        }

        /** Inicializadores de constantes e de variáveis globais, na ordem do arquivo (seção 22.2). */
        public void verificarGlobais(Programa programa) {
            for (Declaracao global : programa.globais()) {
                switch (global) {
                    case Constante constante -> this.verificarConstante(constante);
                    case Variavel variavel -> this.verificarVariavelGlobal(variavel);
                }
            }
        }

        /**
         * O inicializador deve ser compatível com o tipo declarado e constante; o valor fica
         * guardado para as referências seguintes. Vale para constantes globais e locais.
         */
        public void verificarConstante(Constante constante) {
            Simbolo simbolo = this.simboloDe(constante);
            Optional<ValorConstante> valor = this.inicializadorConstante(constante.nome(), constante.valor(), simbolo.tipo());
            if (valor.isPresent()) {
                this.constantes.put(simbolo, valor.get());
            } else {
                this.constantesInvalidas.add(simbolo);
            }
        }

        // Global sem inicializador é o instante adiado: a passada de nomes já conferiu.
        private void verificarVariavelGlobal(Variavel variavel) {
            if (variavel.inicializador().isPresent()) {
                this.inicializadorConstante(variavel.nome(), variavel.inicializador().get(), this.simboloDe(variavel).tipo());
            }
        }

        // Vazio se houve erro (já reportado) ou se o inicializador não é constante (reportado aqui).
        private Optional<ValorConstante> inicializadorConstante(Identificador nome, Expressao valor, TipoSemantico tipo) {
            if (this.exigir(valor, tipo).erro()) {
                return Optional.empty();
            }
            Optional<ValorConstante> constante = this.valorConstante(valor);
            if (constante.isEmpty()) {
                this.reportar(valor, "Inicializador não constante: " + nome.texto());
            }
            return constante;
        }

        // ---- nós simples ----

        private TipoSemantico literal(Literal literal, Contexto contexto) {
            return switch (literal.categoria()) {
                case INTEIRO -> {
                    // o numeral adota o tipo inteiro do contexto; sem ele (ou com contexto que
                    // não é inteiro: o contexto não vira duinë), canat
                    TipoInteiro tipo = contexto.inteiro().orElse(TipoInteiro.CANAT);
                    yield this.concluir(literal, tipo, AvaliadorConstante.literalInteiro(literal.valorInteiro(), tipo));
                }
                case REAL -> this.concluir(literal, Basico.REAL, AvaliadorConstante.literalReal(literal.lexema()));
                case TEXTO -> this.constante(literal, Basico.TEXTO, new ValorConstante.Texto(literal.lexema()));
                case VERDADEIRO -> this.constante(literal, Basico.LOGICO, new ValorConstante.Logico(true));
                case FALSO -> this.constante(literal, Basico.LOGICO, new ValorConstante.Logico(false));
                case ALTO -> this.constante(literal, Basico.NIVEL, new ValorConstante.Nivel(true));
                case BAIXO -> this.constante(literal, Basico.NIVEL, new ValorConstante.Nivel(false));
            };
        }

        // O tipo vem do símbolo ligado pela passada de nomes. Recurso e parâmetro de recurso
        // têm tipo de recurso: só servem de argumento, e qualquer outro uso falha na regra do
        // operador ou na compatibilidade.
        private TipoSemantico nome(Nome nome) {
            Simbolo simbolo = this.simboloDe(nome);
            if (simbolo.chamavel()) {
                return this.erro(nome, "Identificador não representa valor: " + nome.texto());
            }
            if (simbolo.tipo().erro() || this.constantesInvalidas.contains(simbolo)) {
                return Basico.ERRO;
            }
            Optional.ofNullable(this.constantes.get(simbolo)).ifPresent(valor -> this.gravarValor(nome, valor));
            return simbolo.tipo();
        }

        // Só o tipo do resultado: o recurso lido é conferido na issue #19.
        private TipoSemantico leitura(Leitura leitura) {
            return switch (leitura.tipo()) {
                case DIGITAL -> Basico.NIVEL;
                case ANALOGICA -> new TipoInteiro(false, 16);
                case SERIAL -> Basico.OPCIONAL;
                case RELOGIO -> Basico.INSTANTE;
            };
        }

        // ---- diagnósticos e resultado ----

        /** Registra um erro na posição do nó. */
        public void reportar(No no, String mensagem) {
            this.problemas.add(new Diagnostico(no.posicao(), mensagem));
        }

        /** O resultado até agora: uma cópia imutável, a sessão pode continuar. */
        public ResultadoTipos resultado() {
            return new ResultadoTipos(this.tipos, this.valores, this.limitesDinamicos, this.problemas);
        }

        // ---- apoio das classes TipagemDe... (mesmo pacote) ----

        TipoSemantico erro(No no, String mensagem) {
            return this.erroEm(no.posicao(), mensagem);
        }

        // Erro numa posição que não é a do nó: o operador binário aponta o token do operador.
        TipoSemantico erroEm(Posicao posicao, String mensagem) {
            this.problemas.add(new Diagnostico(posicao, mensagem));
            return Basico.ERRO;
        }

        // Valor calculado: grava e devolve o tipo; falha: reporta e devolve ERRO.
        TipoSemantico concluir(Expressao expressao, TipoSemantico tipo, Avaliacao avaliacao) {
            return this.concluirEm(expressao, expressao.posicao(), tipo, avaliacao);
        }

        // Igual a concluir, mas a falha é reportada em 'posicao' (usado pelo operador binário).
        TipoSemantico concluirEm(Expressao expressao, Posicao posicao, TipoSemantico tipo, Avaliacao avaliacao) {
            return switch (avaliacao) {
                case Avaliacao.Valor valor -> this.constante(expressao, tipo, valor.valor());
                case Avaliacao.Falha falha -> this.erroEm(posicao, falha.mensagem());
            };
        }

        private TipoSemantico constante(Expressao expressao, TipoSemantico tipo, ValorConstante valor) {
            this.gravarValor(expressao, valor);
            return tipo;
        }

        void gravarValor(Expressao expressao, ValorConstante valor) {
            this.valores.put(expressao, valor);
        }

        // Só para o literal sob negação imediata, tipado junto do pai (veja TipagemDeOperadores).
        void gravarTipo(Expressao expressao, TipoSemantico tipo) {
            this.tipos.put(expressao, tipo);
        }

        void registrarLimiteDinamico(AcessoVetor acesso) {
            this.limitesDinamicos.add(acesso);
        }

        ConversorDeTipos conversor() {
            return this.conversor;
        }

        // Nó sem vínculo é bug de quem montou a AST (outra AST, ou a passada de nomes não a percorreu).
        Simbolo simboloDe(No no) {
            return this.nomes.simboloDe(no).orElseThrow(() -> new IllegalStateException(
                    "Sem vínculo para o nó em " + no.posicao() + " (" + no
                            + "): a passada de tipos precisa da mesma AST da passada de nomes"));
        }
    }
}
