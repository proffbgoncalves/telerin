package br.edu.iff.telerin.semantica.tipos;

import static br.edu.iff.telerin.ast.Ast.P;

import br.edu.iff.telerin.ast.Binaria;
import br.edu.iff.telerin.ast.Conversao;
import br.edu.iff.telerin.ast.Duracao;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.ast.Identificador;
import br.edu.iff.telerin.ast.Inteiro;
import br.edu.iff.telerin.ast.Leitura;
import br.edu.iff.telerin.ast.ListaVetor;
import br.edu.iff.telerin.ast.Literal;
import br.edu.iff.telerin.ast.No;
import br.edu.iff.telerin.ast.Nome;
import br.edu.iff.telerin.ast.OperacaoBits;
import br.edu.iff.telerin.ast.Posicao;
import br.edu.iff.telerin.ast.Programa;
import br.edu.iff.telerin.ast.TipoSimples;
import br.edu.iff.telerin.ast.Unaria;
import br.edu.iff.telerin.semantica.Diagnostico;
import br.edu.iff.telerin.semantica.nomes.ResolvedorNomes;
import br.edu.iff.telerin.semantica.nomes.ResultadoNomes;
import br.edu.iff.telerin.semantica.simbolo.Simbolo;
import br.edu.iff.telerin.semantica.simbolo.Simbolo.Categoria;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.Capacidade;
import br.edu.iff.telerin.semantica.tipo.TipoRecurso;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import br.edu.iff.telerin.semantica.tipos.VerificadorTipos.Sessao;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// Monta o que a passada de nomes entregaria, sem depender dela (a passada de nomes II ainda não
// existe): símbolos e nós de uso ligados à mão, por identidade. Também cria os nós de expressão
// que o Ast comum não tem. Os nós saem em 1:1; passe a posição quando ela fizer parte do teste.
final class Cenario {

    private final Map<No, Simbolo> vinculos = new IdentityHashMap<>();
    private final List<Nome> usosGlobais = new ArrayList<>();
    // ResultadoNomes copia o mapa ao nascer: usos criados depois de nomes() não seriam vistos
    private boolean selado;

    // ---- símbolos e usos ----

    Simbolo simbolo(String nome, Categoria categoria, TipoSemantico tipo, Simbolo... parametros) {
        return new Simbolo(nome, categoria, tipo, Arrays.asList(parametros), new Identificador(P, nome));
    }

    Simbolo variavel(String nome, TipoSemantico tipo) {
        return this.simbolo(nome, Categoria.VARIAVEL, tipo);
    }

    Simbolo parametro(String nome, TipoSemantico tipo) {
        return this.simbolo(nome, Categoria.PARAMETRO, tipo);
    }

    Simbolo constante(String nome, TipoSemantico tipo) {
        return this.simbolo(nome, Categoria.CONSTANTE, tipo);
    }

    Simbolo recurso(String nome, Capacidade capacidade) {
        return this.simbolo(nome, Categoria.RECURSO, new TipoRecurso(capacidade));
    }

    Simbolo funcao(String nome, TipoSemantico retorno, Simbolo... parametros) {
        Categoria categoria = retorno == Basico.VAZIO ? Categoria.PROCEDIMENTO : Categoria.FUNCAO;
        return this.simbolo(nome, categoria, retorno, parametros);
    }

    // Uma nova ocorrência do nome, ligada ao símbolo.
    Nome uso(Simbolo simbolo) {
        return this.uso(P, simbolo);
    }

    Nome uso(Posicao posicao, Simbolo simbolo) {
        this.exigirAberto();
        Nome nome = new Nome(posicao, simbolo.nome());
        this.vinculos.put(nome, simbolo);
        return nome;
    }

    // Uso de um nome global que só existirá depois de resolver(programa): fica ligado pelo
    // nome ao símbolo que o ResolvedorNomes real criar.
    Nome usoGlobal(String texto) {
        Nome nome = new Nome(P, texto);
        this.usosGlobais.add(nome);
        return nome;
    }

    Nome usoGlobal(Posicao posicao, String texto) {
        Nome nome = new Nome(posicao, texto);
        this.usosGlobais.add(nome);
        return nome;
    }

    // ---- resultado da passada de nomes ----

    private void exigirAberto() {
        if (this.selado) {
            throw new IllegalStateException("Crie os nós de uso antes de pedir a sessão ao cenário");
        }
    }

    ResultadoNomes nomes() {
        this.selado = true;
        return new ResultadoNomes(this.vinculos, List.of());
    }

    // As declarações vêm do ResolvedorNomes de verdade e os usos globais são ligados por nome.
    // Se a resolução tiver problemas, devolve-os (o teste de recusa usa isto).
    ResultadoNomes resolver(Programa programa) {
        this.selado = true;
        ResultadoNomes real = ResolvedorNomes.resolver(programa);
        Map<No, Simbolo> todos = new IdentityHashMap<>(this.vinculos);
        todos.putAll(real.vinculos());
        for (Nome uso : this.usosGlobais) {
            Optional<Simbolo> alvo = real.simbolosGlobais().stream()
                    .filter(simbolo -> simbolo.nome().equals(uso.texto()))
                    .findFirst();
            alvo.ifPresent(simbolo -> todos.put(uso, simbolo));
        }
        return new ResultadoNomes(todos, real.problemas(), real.simbolosGlobais());
    }

    Sessao sessao() {
        return VerificadorTipos.sessao(this.nomes());
    }

    // ---- nós de expressão que o Ast comum não monta ----

    static Unaria nao(Posicao posicao, Expressao operando) {
        return new Unaria(posicao, Unaria.Operador.NEGACAO_LOGICA, operando);
    }

    static Unaria nao(Expressao operando) {
        return new Unaria(P, Unaria.Operador.NEGACAO_LOGICA, operando);
    }

    static Unaria menos(Posicao posicao, Expressao operando) {
        return new Unaria(posicao, Unaria.Operador.MENOS, operando);
    }

    // O token do operador fica quatro colunas depois do início do operando esquerdo, para os
    // testes distinguirem as duas posições (os diagnósticos de operação apontam o operador).
    static Posicao operadorDe(Posicao inicio) {
        return new Posicao(inicio.linha(), inicio.coluna() + 4);
    }

    static Binaria bin(Posicao posicao, Binaria.Operador operador, Expressao esquerda, Expressao direita) {
        return new Binaria(posicao, operador, operadorDe(posicao), esquerda, direita);
    }

    static Binaria bin(Posicao posicao, Posicao posicaoOperador, Binaria.Operador operador, Expressao esquerda,
                       Expressao direita) {
        return new Binaria(posicao, operador, posicaoOperador, esquerda, direita);
    }

    static Conversao conv(TipoSimples.Base destino, Expressao operando) {
        return new Conversao(P, new TipoSimples(P, destino), operando);
    }

    static Conversao conv(Posicao posicao, TipoSimples.Base destino, Expressao operando) {
        return new Conversao(posicao, new TipoSimples(P, destino), operando);
    }

    static Conversao conv(Posicao posicao, TipoSimples.Base destino, String largura, Expressao operando) {
        return new Conversao(posicao, new TipoSimples(P, destino, Optional.of(new Inteiro(P, largura))), operando);
    }

    // A largura escrita ganha posição própria: "Largura inválida" aponta para ela.
    static Conversao conv(Posicao posicao, TipoSimples.Base destino, Posicao posicaoLargura, String largura,
                          Expressao operando) {
        return new Conversao(posicao, new TipoSimples(P, destino, Optional.of(new Inteiro(posicaoLargura, largura))),
                operando);
    }

    static Literal real(Posicao posicao, String lexema) {
        return new Literal(posicao, Literal.Categoria.REAL, lexema);
    }

    static Duracao duracao(Posicao posicao, String numerador, String denominador) {
        return new Duracao(posicao, new Inteiro(P, numerador), new Inteiro(P, denominador));
    }

    static ListaVetor lista(Posicao posicao, Expressao... elementos) {
        return new ListaVetor(posicao, List.of(elementos));
    }

    static ListaVetor lista(Expressao... elementos) {
        return lista(P, elementos);
    }

    static Leitura leitura(Leitura.Tipo tipo) {
        return new Leitura(P, tipo, Optional.empty());
    }

    // ye_min<8>(a, b), heco_min, heco_aba, þarma_min, forma_min
    static OperacaoBits bits(Posicao posicao, OperacaoBits.Operador operador, Posicao posicaoLargura,
                             String largura, Expressao primeiro, Expressao segundo) {
        return new OperacaoBits(posicao, operador, new Inteiro(posicaoLargura, largura), primeiro,
                Optional.of(segundo));
    }

    static OperacaoBits bits(OperacaoBits.Operador operador, String largura, Expressao primeiro,
                             Expressao segundo) {
        return bits(P, operador, P, largura, primeiro, segundo);
    }

    static OperacaoBits complemento(String largura, Expressao operando) {
        return new OperacaoBits(P, OperacaoBits.Operador.COMPLEMENTO, new Inteiro(P, largura), operando,
                Optional.empty());
    }

    // ---- consulta ----

    static List<String> mensagens(Sessao sessao) {
        return sessao.resultado().problemas().stream().map(Diagnostico::mensagem).toList();
    }

    static List<Posicao> posicoes(Sessao sessao) {
        return sessao.resultado().problemas().stream().map(Diagnostico::posicao).toList();
    }

    static List<Posicao> posicoes(ResultadoTipos resultado) {
        return resultado.problemas().stream().map(Diagnostico::posicao).toList();
    }

    static List<String> mensagens(ResultadoTipos resultado) {
        return resultado.problemas().stream().map(Diagnostico::mensagem).toList();
    }
}
