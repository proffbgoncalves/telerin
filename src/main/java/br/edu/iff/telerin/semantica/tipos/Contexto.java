package br.edu.iff.telerin.semantica.tipos;

import static java.util.Objects.requireNonNull;

import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import br.edu.iff.telerin.semantica.tipo.Vetor;
import java.util.Optional;

// O tipo que o lugar onde a expressão aparece espera (destino, retorno, parâmetro, elemento de
// lista, o outro operando já tipado). Serve só para o que ainda não tem tipo próprio: o
// numeral inteiro adota um contexto inteiro e a lista vetorial exige um contexto vetorial.
// Nunca decide o tipo de uma expressão que já o tem; quem confere a compatibilidade é
// Sessao.exigir. Contexto ERRO equivale a nenhum, para não gerar mensagem em cascata.
public record Contexto(Optional<TipoSemantico> esperado) {

    public static final Contexto SEM_CONTEXTO = new Contexto(Optional.empty());

    public Contexto {
        requireNonNull(esperado, "esperado");
        esperado = esperado.filter(tipo -> !tipo.erro());
    }

    public static Contexto de(TipoSemantico esperado) {
        return new Contexto(Optional.of(esperado));
    }

    public Optional<TipoInteiro> inteiro() {
        return this.esperado.flatMap(tipo -> tipo instanceof TipoInteiro inteiro
                ? Optional.of(inteiro)
                : Optional.empty());
    }

    public Optional<Vetor> vetor() {
        return this.esperado.flatMap(tipo -> tipo instanceof Vetor vetor
                ? Optional.of(vetor)
                : Optional.empty());
    }
}
