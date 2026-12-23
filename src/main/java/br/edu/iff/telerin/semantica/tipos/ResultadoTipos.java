package br.edu.iff.telerin.semantica.tipos;

import static java.util.Objects.requireNonNull;

import br.edu.iff.telerin.ast.AcessoVetor;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.semantica.Diagnostico;
import br.edu.iff.telerin.semantica.constantes.ValorConstante;
import br.edu.iff.telerin.semantica.constantes.ValoresConstantes;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

// O que a passada de tipos entrega ao gerador e às passadas seguintes: o tipo de cada
// expressão, o valor das que são constantes, os acessos a vetor cujo limite só se confere em
// execução e os problemas encontrados. Imutável. Os nós são comparados por identidade (dois
// nós iguais por conteúdo podem ser pontos diferentes do programa), então só vale consultar
// com os mesmos nós da AST que foi tipada.
public final class ResultadoTipos implements ValoresConstantes {

    private final Map<Expressao, TipoSemantico> tipos;
    private final Map<Expressao, ValorConstante> constantes;
    private final Set<AcessoVetor> limitesDinamicos;
    private final List<Diagnostico> problemas;

    public ResultadoTipos(Map<Expressao, TipoSemantico> tipos, Map<Expressao, ValorConstante> constantes,
                          Collection<AcessoVetor> limitesDinamicos, List<Diagnostico> problemas) {
        requireNonNull(tipos, "tipos");
        requireNonNull(constantes, "constantes");
        requireNonNull(limitesDinamicos, "limitesDinamicos");
        this.tipos = Collections.unmodifiableMap(new IdentityHashMap<>(tipos));
        this.constantes = Collections.unmodifiableMap(new IdentityHashMap<>(constantes));
        Set<AcessoVetor> limites = Collections.newSetFromMap(new IdentityHashMap<>());
        limites.addAll(limitesDinamicos);
        this.limitesDinamicos = Collections.unmodifiableSet(limites);
        this.problemas = problemas.stream().sorted().toList();
    }

    // O tipo gravado para a expressão. Vazio se ela não foi tipada.
    public Optional<TipoSemantico> tipoDe(Expressao expressao) {
        return Optional.ofNullable(this.tipos.get(expressao));
    }

    public Map<Expressao, TipoSemantico> tipos() {
        return this.tipos;
    }

    // O valor das expressões constantes (literal, constante nomeada, operação sobre constantes):
    // o gerador pode emitir o valor sem percorrer a expressão.
    @Override
    public Optional<ValorConstante> valorConstante(Expressao expressao) {
        return Optional.ofNullable(this.constantes.get(expressao));
    }

    // Acessos a vetor com índice não constante: o código gerado verifica 0 <= índice < tamanho
    // antes do acesso e falha com V-INDEX.
    public Set<AcessoVetor> limitesDinamicos() {
        return this.limitesDinamicos;
    }

    public boolean exigeVerificacaoDeLimites(AcessoVetor acesso) {
        return this.limitesDinamicos.contains(acesso);
    }

    // Em ordem de posição no arquivo.
    public List<Diagnostico> problemas() {
        return this.problemas;
    }

    public boolean semErros() {
        return this.problemas.isEmpty();
    }
}
