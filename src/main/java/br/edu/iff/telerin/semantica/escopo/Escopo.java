package br.edu.iff.telerin.semantica.escopo;

import static java.util.Objects.requireNonNull;

import br.edu.iff.telerin.semantica.simbolo.Simbolo;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// Uma região de nomes encadeada com a que a envolve. O escopo global não tem pai.
public final class Escopo {

    private final Escopo pai;
    private final Map<String, Simbolo> simbolos = new LinkedHashMap<>();

    private Escopo(Escopo pai) {
        this.pai = pai;
    }

    public static Escopo global() {
        return new Escopo(null);
    }

    public Escopo filho() {
        return new Escopo(this);
    }

    public Optional<Escopo> pai() {
        return Optional.ofNullable(this.pai);
    }

    // Declara neste escopo. Se o nome já existe aqui, devolve false e não troca o símbolo.
    // Não olha os escopos de fora: proibir sombreamento é decisão de quem chama (veja visivel).
    public boolean declarar(Simbolo simbolo) {
        requireNonNull(simbolo, "simbolo");
        return this.simbolos.putIfAbsent(simbolo.nome(), simbolo) == null;
    }

    // Só neste escopo, sem subir.
    public Optional<Simbolo> local(String nome) {
        return Optional.ofNullable(this.simbolos.get(nome));
    }

    // Neste escopo e, se faltar, nos que o envolvem; o mais interno vence.
    public Optional<Simbolo> resolver(String nome) {
        for (Escopo atual = this; atual != null; atual = atual.pai) {
            Simbolo simbolo = atual.simbolos.get(nome);
            if (simbolo != null) {
                return Optional.of(simbolo);
            }
        }
        return Optional.empty();
    }

    // O nome já existe aqui ou em algum escopo de fora? É o teste do sombreamento proibido:
    // uma declaração nova só é aceita se o nome ainda não estiver visível.
    public boolean visivel(String nome) {
        return this.resolver(nome).isPresent();
    }

    // Os símbolos deste escopo, na ordem de declaração.
    public List<Simbolo> simbolos() {
        return List.copyOf(this.simbolos.values());
    }
}
