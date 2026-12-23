package br.edu.iff.telerin.ri;

import br.edu.iff.telerin.ast.Constante;
import br.edu.iff.telerin.ast.Declaracao;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.ast.Funcao;
import br.edu.iff.telerin.ast.Programa;
import br.edu.iff.telerin.ast.Recurso;
import br.edu.iff.telerin.semantica.ResultadoSemantico;
import br.edu.iff.telerin.semantica.tipo.Basico;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// Da AST conferida à representação. Só aceita um programa sem erros semânticos: a tradução não repete
// nenhuma verificação da Etapa 4.
public final class Tradutor {

    private final Ambiente ambiente;

    private Tradutor(Ambiente ambiente) {
        this.ambiente = ambiente;
    }

    public static ProgramaRi traduzir(Programa programa, ResultadoSemantico semantica) {
        if (!semantica.semErros() || semantica.tipos().isEmpty()) {
            throw new IllegalArgumentException("Só se traduz um programa sem erros semânticos");
        }
        return new Tradutor(new Ambiente(programa, semantica.nomes(), semantica.tipos().get())).programa(programa);
    }

    private ProgramaRi programa(Programa programa) {
        List<ProgramaRi.Recurso> recursos = programa.recursos().stream().map(this::recurso).toList();
        List<ProgramaRi.Global> globais = new ArrayList<>();
        programa.globais().forEach(global -> this.global(global, globais));
        List<ProgramaRi.Funcao> funcoes = programa.funcoes().stream().map(this::funcao).toList();
        return new ProgramaRi(recursos, globais, funcoes,
                TradutorComandos.rotina(programa.minya(), this.ambiente),
                TradutorComandos.rotina(programa.vola(), this.ambiente));
    }

    private ProgramaRi.Recurso recurso(Recurso recurso) {
        return new ProgramaRi.Recurso(this.ambiente.declarar(recurso, Variavel.Especie.RECURSO),
                recurso.pino().tipo(), recurso.pino().numero().valor().intValueExact(),
                recurso.valorInicial().map(this::constante));
    }

    // Constante de texto não é declarada: o valor entra no lugar de cada uso.
    private void global(Declaracao declaracao, List<ProgramaRi.Global> globais) {
        switch (declaracao) {
            case Constante constante -> {
                Variavel variavel = this.ambiente.declarar(constante, Variavel.Especie.CONSTANTE);
                if (variavel.tipo() != Basico.TEXTO) {
                    globais.add(new ProgramaRi.Global(variavel, Optional.of(this.constante(constante.valor()))));
                }
            }
            case br.edu.iff.telerin.ast.Variavel variavel -> globais.add(new ProgramaRi.Global(
                    this.ambiente.declarar(variavel, Variavel.Especie.GLOBAL),
                    variavel.inicializador().map(this::constante)));
        }
    }

    private Valor constante(Expressao expressao) {
        return this.ambiente.constante(expressao).orElseThrow(() ->
                new IllegalStateException("Inicializador sem valor constante em " + expressao.posicao()));
    }

    private ProgramaRi.Funcao funcao(Funcao funcao) {
        List<Variavel> parametros = funcao.parametros().stream()
                .map(parametro -> this.ambiente.declarar(parametro, Variavel.Especie.PARAMETRO)).toList();
        return new ProgramaRi.Funcao(funcao.nome().texto(), this.ambiente.simbolo(funcao).tipo(), parametros,
                TradutorComandos.rotina(funcao.corpo(), this.ambiente));
    }
}
