package br.edu.iff.telerin.semantica.tipos;

import br.edu.iff.telerin.ast.Binaria;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.ast.Literal;
import br.edu.iff.telerin.ast.Unaria;
import br.edu.iff.telerin.semantica.constantes.AvaliadorConstante;
import br.edu.iff.telerin.semantica.constantes.ValorConstante;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import br.edu.iff.telerin.semantica.tipos.VerificadorTipos.Sessao;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;

// Unária e binária sem promoção (seção 22.3), com o contexto inteiro do numeral.
//
// Numeral = expressão feita só de literais inteiros e operações aritméticas: não tem tipo
// próprio e adota o do contexto. Para cada nó escolhe-se o contexto ANTES de tipá-lo, assim
// ele é tipado uma única vez: o operando já tipado vem primeiro e o numeral irmão adota o
// tipo dele; dois numerais adotam o contexto de fora; comparação e operador lógico não dão
// contexto inteiro aos operandos. O valor gravado de cada nó é sempre concreto (nunca
// Basico.NUMERAL): o numeral é uma classificação (semTipo), não um tipo gravado.
//
// Limite conhecido: a tipagem é recursiva, então cadeias de operadores com algumas centenas
// de operandos já usam bastante pilha (600 operandos passam; por volta de 900 níveis aninhados
// o StackOverflowError da JVM pode aparecer). A classificação semTipo é memoizada, sem custo
// quadrático.
final class TipagemDeOperadores {

    private record Operandos(TipoSemantico esquerda, TipoSemantico direita) {
    }

    private final Sessao sessao;
    // classificação por nó (identidade: dois literais iguais por conteúdo são nós diferentes)
    private final Map<Expressao, Boolean> numerais = new IdentityHashMap<>();

    TipagemDeOperadores(Sessao sessao) {
        this.sessao = sessao;
    }

    // Literal inteiro, negação de numeral ou aritmética entre numerais. Cada nó é classificado
    // uma vez só: sem o cache, cada nível da cadeia revisitaria a subárvore inteira.
    boolean semTipo(Expressao expressao) {
        Boolean conhecido = this.numerais.get(expressao);
        if (conhecido != null) {
            return conhecido;
        }
        boolean numeral = this.classificar(expressao);
        this.numerais.put(expressao, numeral);
        return numeral;
    }

    private boolean classificar(Expressao expressao) {
        if (expressao instanceof Literal literal) {
            return literal.categoria() == Literal.Categoria.INTEIRO;
        }
        if (expressao instanceof Unaria unaria) {
            return unaria.operador() == Unaria.Operador.MENOS && this.semTipo(unaria.operando());
        }
        if (expressao instanceof Binaria binaria) {
            return binaria.operador().aritmetico() && this.semTipo(binaria.esquerda())
                    && this.semTipo(binaria.direita());
        }
        return false;
    }

    // ---- unária ----

    TipoSemantico unaria(Unaria unaria, Contexto contexto) {
        boolean negacao = unaria.operador() == Unaria.Operador.MENOS;
        if (negacao && unaria.operando() instanceof Literal literal && this.semTipo(literal)) {
            return this.literalNegado(unaria, literal, contexto);
        }
        TipoSemantico operando = this.sessao.tipoDe(unaria.operando(), negacao ? contexto : Contexto.SEM_CONTEXTO);
        if (operando.erro()) {
            return Basico.ERRO;
        }
        Optional<TipoSemantico> resultado = RegrasDeOperadores.unaria(unaria.operador(), operando);
        if (resultado.isEmpty()) {
            return this.sessao.erro(unaria, "Operador " + unaria.operador().lexema() + " incompatível com " + operando);
        }
        Optional<ValorConstante> valor = this.sessao.valorConstante(unaria.operando());
        if (valor.isEmpty()) {
            return resultado.get();
        }
        return this.sessao.concluir(unaria, resultado.get(), AvaliadorConstante.unaria(unaria.operador(), valor.get()));
    }

    // -128 é um literal só: o 128 sozinho não cabe em canat<8>, mas o valor negado cabe. O
    // literal interno é tipado aqui, junto do pai, e fica sem valor (128 não é constante válida).
    private TipoSemantico literalNegado(Unaria unaria, Literal literal, Contexto contexto) {
        TipoInteiro tipo = contexto.inteiro().orElse(TipoInteiro.CANAT);
        this.sessao.gravarTipo(literal, tipo);
        return this.sessao.concluir(unaria, tipo, AvaliadorConstante.negacaoDeLiteral(literal.valorInteiro(), tipo));
    }

    // ---- binária ----

    TipoSemantico binaria(Binaria binaria, Contexto contexto) {
        Contexto dosOperandos = binaria.operador().aritmetico() ? contexto : Contexto.SEM_CONTEXTO;
        Operandos operandos = this.tiparOperandos(binaria, dosOperandos);
        if (operandos.esquerda().erro() || operandos.direita().erro()) {
            return Basico.ERRO;
        }
        Optional<TipoSemantico> resultado = RegrasDeOperadores.binaria(
                binaria.operador(), operandos.esquerda(), operandos.direita());
        if (resultado.isEmpty()) {
            return this.sessao.erroEm(binaria.posicaoOperador(), "Operador " + binaria.operador().lexema()
                    + " incompatível com " + operandos.esquerda() + " e " + operandos.direita());
        }
        return this.avaliar(binaria, resultado.get());
    }

    // O numeral irmão de um operando já tipado adota o tipo dele, se for inteiro; se o outro
    // for duinë, por exemplo, o numeral fica canat e a operação é rejeitada (sem promoção).
    private Operandos tiparOperandos(Binaria binaria, Contexto contexto) {
        Expressao esquerda = binaria.esquerda();
        Expressao direita = binaria.direita();
        boolean numeralEsquerda = this.semTipo(esquerda);
        boolean numeralDireita = this.semTipo(direita);
        if (numeralEsquerda && !numeralDireita) {
            TipoSemantico tipoDireita = this.sessao.tipoDe(direita, contexto);
            return new Operandos(this.sessao.tipoDe(esquerda, this.contextoDoNumeral(tipoDireita, contexto)), tipoDireita);
        }
        if (!numeralEsquerda && numeralDireita) {
            TipoSemantico tipoEsquerda = this.sessao.tipoDe(esquerda, contexto);
            return new Operandos(tipoEsquerda, this.sessao.tipoDe(direita, this.contextoDoNumeral(tipoEsquerda, contexto)));
        }
        return new Operandos(this.sessao.tipoDe(esquerda, contexto), this.sessao.tipoDe(direita, contexto));
    }

    private Contexto contextoDoNumeral(TipoSemantico irmao, Contexto contexto) {
        if (irmao instanceof TipoInteiro) {
            return Contexto.de(irmao);
        }
        // irmão com erro já foi reportado: o numeral segue o contexto de fora, sem inventar outro
        return irmao.erro() ? contexto : Contexto.SEM_CONTEXTO;
    }

    // Com os dois lados constantes calcula na largura do tipo (e confere a faixa de cada
    // operação). Divisor constante zero é rejeitado mesmo com dividendo desconhecido.
    private TipoSemantico avaliar(Binaria binaria, TipoSemantico tipo) {
        Optional<ValorConstante> esquerda = this.sessao.valorConstante(binaria.esquerda());
        Optional<ValorConstante> direita = this.sessao.valorConstante(binaria.direita());
        Optional<String> zero = direita.flatMap(valor -> AvaliadorConstante.divisaoPorZero(binaria.operador(), valor));
        if (zero.isPresent()) {
            return this.sessao.erroEm(binaria.posicaoOperador(), zero.get());
        }
        if (esquerda.isEmpty() || direita.isEmpty()) {
            return tipo;
        }
        return this.sessao.concluirEm(binaria, binaria.posicaoOperador(), tipo,
                AvaliadorConstante.binaria(binaria.operador(), esquerda.get(), direita.get()));
    }
}
