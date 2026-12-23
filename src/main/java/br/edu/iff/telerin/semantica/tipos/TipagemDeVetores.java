package br.edu.iff.telerin.semantica.tipos;

import br.edu.iff.telerin.ast.AcessoVetor;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.ast.ListaVetor;
import br.edu.iff.telerin.semantica.constantes.NumeroEmMensagem;
import br.edu.iff.telerin.semantica.constantes.ValorConstante;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import br.edu.iff.telerin.semantica.tipo.Vetor;
import br.edu.iff.telerin.semantica.tipos.VerificadorTipos.Sessao;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// Acesso a elemento e lista vetorial (seções 20 e 22.6).
final class TipagemDeVetores {

    private final Sessao sessao;

    TipagemDeVetores(Sessao sessao) {
        this.sessao = sessao;
    }

    // ---- vetor[índice] ----

    // O índice aceita qualquer tipo inteiro. Índice constante fora de 0..tamanho-1 é rejeitado
    // na compilação; o não constante entra em limitesDinamicos e o gerador o confere (V-INDEX).
    TipoSemantico acesso(AcessoVetor acesso) {
        TipoSemantico base = this.sessao.tipoDe(acesso.vetor());
        TipoSemantico indice = this.sessao.tipoDe(acesso.indice());
        boolean falhou = base.erro() || indice.erro();
        if (!base.erro() && !(base instanceof Vetor)) {
            this.sessao.reportar(acesso.vetor(), "Valor não é vetor: " + acesso.vetor().texto());
            falhou = true;
        }
        if (!indice.erro() && !(indice instanceof TipoInteiro)) {
            this.sessao.reportar(acesso.indice(), "Índice de vetor deve ser inteiro: " + indice);
            falhou = true;
        }
        if (falhou) {
            return Basico.ERRO;
        }
        Vetor vetor = (Vetor) base;
        Optional<BigInteger> posicao = this.sessao.constanteInteira(acesso.indice());
        if (posicao.isEmpty()) {
            this.sessao.registrarLimiteDinamico(acesso);
        } else if (!dentro(posicao.get(), vetor)) {
            return this.sessao.erro(acesso.indice(),
                    "Índice " + NumeroEmMensagem.de(posicao.get()) + " fora do intervalo 0 a "
                            + (vetor.tamanho() - 1));
        }
        return vetor.elemento();
    }

    private static boolean dentro(BigInteger posicao, Vetor vetor) {
        return posicao.signum() >= 0 && posicao.compareTo(BigInteger.valueOf(vetor.tamanho())) < 0;
    }

    // ---- [a, b, c] ----

    // A lista não tem tipo próprio: o contexto dá o tipo e o comprimento e contextualiza os
    // elementos. Lista vazia, sem contexto vetorial ou de comprimento errado é rejeitada.
    // Todos os elementos são tipados mesmo assim, para os erros deles aparecerem.
    TipoSemantico lista(ListaVetor lista, Contexto contexto) {
        Optional<Vetor> esperado = contexto.vetor();
        boolean falhou = this.conferirLista(lista, contexto, esperado);
        List<ValorConstante> valores = new ArrayList<>();
        for (Expressao elemento : lista.elementos()) {
            TipoSemantico tipo = esperado.isPresent()
                    ? this.sessao.exigir(elemento, esperado.get().elemento())
                    : this.sessao.tipoDe(elemento);
            falhou |= tipo.erro();
            this.sessao.valorConstante(elemento).ifPresent(valores::add);
        }
        if (falhou || esperado.isEmpty()) {
            return Basico.ERRO;
        }
        if (valores.size() == lista.elementos().size()) {
            this.sessao.gravarValor(lista, new ValorConstante.Vetor(valores));
        }
        return esperado.get();
    }

    // Reporta o que há de errado com a lista em si. Devolve true se algo foi reportado.
    private boolean conferirLista(ListaVetor lista, Contexto contexto, Optional<Vetor> esperado) {
        if (lista.elementos().isEmpty()) {
            this.sessao.reportar(lista, "Lista vetorial vazia");
            return true;
        }
        if (contexto.esperado().isEmpty()) {
            this.sessao.reportar(lista, "Lista vetorial sem tipo esperado");
            return true;
        }
        if (esperado.isEmpty()) {
            this.sessao.reportar(lista, "Tipos incompatíveis: esperado " + contexto.esperado().get()
                    + " recebido lista vetorial");
            return true;
        }
        int comprimento = esperado.get().tamanho();
        if (lista.elementos().size() != comprimento) {
            this.sessao.reportar(lista, "Lista vetorial espera " + comprimento + " elemento(s), recebeu "
                    + lista.elementos().size());
            return true;
        }
        return false;
    }
}
