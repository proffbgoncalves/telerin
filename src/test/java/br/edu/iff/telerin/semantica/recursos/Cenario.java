package br.edu.iff.telerin.semantica.recursos;

import static br.edu.iff.telerin.ast.Ast.em;
import static br.edu.iff.telerin.ast.Ast.id;
import static br.edu.iff.telerin.ast.Ast.tipo;

import br.edu.iff.telerin.ast.Ast;
import br.edu.iff.telerin.ast.Bloco;
import br.edu.iff.telerin.ast.Declaracao;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.ast.Funcao;
import br.edu.iff.telerin.ast.InicioSerial;
import br.edu.iff.telerin.ast.Inteiro;
import br.edu.iff.telerin.ast.ItemBloco;
import br.edu.iff.telerin.ast.Literal;
import br.edu.iff.telerin.ast.No;
import br.edu.iff.telerin.ast.Nome;
import br.edu.iff.telerin.ast.Pino;
import br.edu.iff.telerin.ast.Posicao;
import br.edu.iff.telerin.ast.Programa;
import br.edu.iff.telerin.ast.Recurso;
import br.edu.iff.telerin.ast.TipoSimples.Base;
import br.edu.iff.telerin.ast.Variavel;
import br.edu.iff.telerin.semantica.Diagnostico;
import br.edu.iff.telerin.semantica.nomes.ResolvedorNomes;
import br.edu.iff.telerin.semantica.nomes.ResultadoNomes;
import br.edu.iff.telerin.semantica.simbolo.Simbolo;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import br.edu.iff.telerin.semantica.tipos.VerificadorTipos;
import br.edu.iff.telerin.semantica.tipos.VerificadorTipos.Sessao;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

// Monta o que a passada de nomes entregaria para programas feitos à mão: ResolvedorNomes dá os
// símbolos das declarações globais e dos parâmetros; aqui cada Nome criado por uso() ou
// usoDeParametro() é ligado ao símbolo da declaração de mesmo nome (a passada de nomes II ainda
// não existe). Um Nome criado com 'new Nome' fica sem vínculo, como um nome que ela rejeitou.
final class Cenario {

    // Colunas das partes de uma declaração de recurso montada por recurso().
    static final int COLUNA_NOME = 20;
    static final int COLUNA_PINO = 27;
    static final int COLUNA_NUMERO = 33;
    static final int COLUNA_VALOR = 40;

    private record UsoDeParametro(Nome nome, String funcao, String parametro) {
    }

    private final List<Nome> usosGlobais = new ArrayList<>();
    private final List<UsoDeParametro> usosDeParametro = new ArrayList<>();
    private final Map<No, Simbolo> usosLocais = new IdentityHashMap<>();

    // ---- nomes usados ----

    Nome uso(String texto) {
        return this.uso(Ast.P, texto);
    }

    Nome uso(Posicao posicao, String texto) {
        Nome nome = new Nome(posicao, texto);
        this.usosGlobais.add(nome);
        return nome;
    }

    Nome usoDeParametro(Posicao posicao, String funcao, String parametro) {
        Nome nome = new Nome(posicao, parametro);
        this.usosDeParametro.add(new UsoDeParametro(nome, funcao, parametro));
        return nome;
    }

    // Nome de variável local, parâmetro de dados ou vínculo han: a passada de nomes II ainda não
    // existe, então ele é ligado a um símbolo avulso do tipo dado.
    Nome usoLocal(Posicao posicao, String texto, TipoSemantico tipo) {
        Nome nome = new Nome(posicao, texto);
        this.usosLocais.put(nome, new Simbolo(texto, Simbolo.Categoria.VARIAVEL, tipo, Ast.id(texto)));
        return nome;
    }

    // Nome de um procedimento (aba_car): serve para provar que o valor sem resultado não se imprime.
    Nome usoDeProcedimento(Posicao posicao, String texto) {
        Nome nome = new Nome(posicao, texto);
        this.usosLocais.put(nome,
                new Simbolo(texto, Simbolo.Categoria.PROCEDIMENTO, Basico.VAZIO, Ast.id(texto)));
        return nome;
    }

    // ---- execução ----

    ResultadoNomes nomes(Programa programa) {
        ResultadoNomes base = ResolvedorNomes.resolver(programa);
        Map<No, Simbolo> vinculos = new IdentityHashMap<>(base.vinculos());
        for (Nome uso : this.usosGlobais) {
            simboloGlobal(programa, base, uso.texto()).ifPresent(simbolo -> vinculos.put(uso, simbolo));
        }
        for (UsoDeParametro uso : this.usosDeParametro) {
            simboloDeParametro(programa, base, uso).ifPresent(simbolo -> vinculos.put(uso.nome(), simbolo));
        }
        vinculos.putAll(this.usosLocais);
        // Sem os problemas de nomes (declarações inválidas de propósito nos testes): a sessão de
        // tipos recusaria um resultado com erros, e aqui só interessam os vínculos.
        return new ResultadoNomes(vinculos, List.of());
    }

    // Roda o verificador com uma sessão de tipos nova e devolve, juntas e em ordem de posição, as
    // mensagens das regras de recursos e as da sessão (tipo, faixa, duração): é o que o integrador vê.
    ResultadoRecursos verificar(Programa programa) {
        ResultadoNomes nomes = this.nomes(programa);
        Sessao sessao = VerificadorTipos.sessao(nomes);
        ResultadoRecursos recursos = new VerificadorRecursos().verificar(programa, nomes, sessao);
        return new ResultadoRecursos(Stream.concat(
                recursos.problemas().stream(), sessao.resultado().problemas().stream()).toList());
    }

    private static Optional<Simbolo> simboloGlobal(Programa programa, ResultadoNomes base, String texto) {
        for (Recurso recurso : programa.recursos()) {
            if (recurso.nome().texto().equals(texto)) {
                return base.simboloDe(recurso);
            }
        }
        for (Declaracao global : programa.globais()) {
            if (global.nome().texto().equals(texto)) {
                return base.simboloDe(global);
            }
        }
        for (Funcao funcao : programa.funcoes()) {
            if (funcao.nome().texto().equals(texto)) {
                return base.simboloDe(funcao);
            }
        }
        return Optional.empty();
    }

    private static Optional<Simbolo> simboloDeParametro(Programa programa, ResultadoNomes base,
                                                        UsoDeParametro uso) {
        return programa.funcoes().stream()
                .filter(funcao -> funcao.nome().texto().equals(uso.funcao()))
                .flatMap(funcao -> funcao.parametros().stream())
                .filter(parametro -> parametro.nome().texto().equals(uso.parametro()))
                .findFirst()
                .flatMap(base::simboloDe);
    }

    // ---- montagem ----

    // "linha:coluna: mensagem" de cada problema, na ordem em que o resultado os entrega.
    static List<String> mensagens(ResultadoRecursos resultado) {
        return resultado.problemas().stream().map(Cenario::formatar).toList();
    }

    static String formatar(Diagnostico diagnostico) {
        return diagnostico.posicao() + ": " + diagnostico.mensagem();
    }

    // leper_car led = leper(13) : dammë;   na linha dada, com as colunas COLUNA_*.
    static Recurso recurso(int linha, Base base, String nome, Pino.Tipo tipoDoPino, String numero) {
        return new Recurso(em(linha, 5), tipo(em(linha, 5), base), id(em(linha, COLUNA_NOME), nome),
                pino(linha, tipoDoPino, numero), Optional.empty());
    }

    static Recurso recurso(int linha, Base base, String nome, Pino.Tipo tipoDoPino, String numero,
                           Expressao valorInicial) {
        return new Recurso(em(linha, 5), tipo(em(linha, 5), base), id(em(linha, COLUNA_NOME), nome),
                pino(linha, tipoDoPino, numero), Optional.of(valorInicial));
    }

    private static Pino pino(int linha, Pino.Tipo tipo, String numero) {
        return new Pino(em(linha, COLUNA_PINO), tipo, new Inteiro(em(linha, COLUNA_NUMERO), numero));
    }

    static Literal inteiroEm(int linha, String lexema) {
        return Ast.num(em(linha, COLUNA_VALOR), lexema);
    }

    static Literal nivelEm(int linha, boolean alto) {
        return new Literal(em(linha, COLUNA_VALOR), alto ? Literal.Categoria.ALTO : Literal.Categoria.BAIXO,
                alto ? "duimë" : "dammë");
    }

    // minya_lambë taxa;   o comando na coluna 5 e a taxa na 18.
    static InicioSerial serial(int linha, String taxa) {
        return new InicioSerial(em(linha, 5), new Inteiro(em(linha, 18), taxa));
    }

    static Bloco bloco(int linha, ItemBloco... itens) {
        return new Bloco(em(linha, 7), List.of(itens));
    }

    // lúmë<lúmë_min> nome;   global adiada, o nome na coluna 15.
    static Variavel instanteGlobal(int linha, String nome) {
        return new Variavel(em(linha, 1), tipo(em(linha, 1), Base.INSTANTE), id(em(linha, 15), nome),
                Optional.empty());
    }

    static Programa programa(List<Recurso> recursos, List<Declaracao> globais, List<Funcao> funcoes,
                             Bloco minya, Bloco vola) {
        return Ast.programa(recursos, globais, funcoes, minya, vola);
    }

    // Só recursos; sem serial, minya e vola vazios.
    static Programa comRecursos(Recurso... recursos) {
        return programa(List.of(recursos), List.of(), List.of(), Ast.bloco(), Ast.bloco());
    }

    // Só recursos, com minya_lambë 9600 como primeiro item de minya.
    static Programa comRecursosESerial(Recurso... recursos) {
        return programa(List.of(recursos), List.of(), List.of(), bloco(90, serial(91, "9600")), Ast.bloco());
    }
}
