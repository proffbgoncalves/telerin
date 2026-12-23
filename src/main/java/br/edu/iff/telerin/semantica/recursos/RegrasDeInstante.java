package br.edu.iff.telerin.semantica.recursos;

import static java.util.Objects.requireNonNull;

import br.edu.iff.telerin.ast.AcessoVetor;
import br.edu.iff.telerin.ast.Atribuicao;
import br.edu.iff.telerin.ast.Chamada;
import br.edu.iff.telerin.ast.Declaracao;
import br.edu.iff.telerin.ast.InicioSerial;
import br.edu.iff.telerin.ast.ItemBloco;
import br.edu.iff.telerin.ast.No;
import br.edu.iff.telerin.ast.Nome;
import br.edu.iff.telerin.ast.Programa;
import br.edu.iff.telerin.ast.TipoSimples;
import br.edu.iff.telerin.ast.Variavel;
import br.edu.iff.telerin.semantica.Diagnostico;
import br.edu.iff.telerin.semantica.nomes.ResultadoNomes;
import br.edu.iff.telerin.semantica.simbolo.Simbolo;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

// Instantes globais adiados (seções 22.2 e 18.2.6): a global lúmë<lúmë_min> sem inicializador
// recebe a primeira atribuição numa sequência incondicional no início de minya (depois do
// minya_lambë, se houver). Enquanto ela não se completa, não se lê instante pendente, não se chama
// função do usuário e nada além de atribuição aparece. Depois dela, o uso é normal.
final class RegrasDeInstante {

    private final ResultadoNomes nomes;
    private final Relator relator;

    RegrasDeInstante(ResultadoNomes nomes, Relator relator) {
        this.nomes = requireNonNull(nomes, "nomes");
        this.relator = requireNonNull(relator, "relator");
    }

    void verificar(Programa programa) {
        Map<Simbolo, Variavel> pendentes = this.instantesAdiados(programa);
        if (pendentes.isEmpty()) {
            return;
        }
        List<ItemBloco> itens = programa.minya().itens();
        // Só um minya_lambë na posição 0 abre caminho; fora do lugar ele já é erro das regras seriais.
        int inicio = !itens.isEmpty() && itens.get(0) instanceof InicioSerial ? 1 : 0;
        for (int i = inicio; i < itens.size(); i++) {
            if (!(itens.get(i) instanceof Atribuicao atribuicao)) {
                this.interromper(itens.get(i), pendentes);
                return;
            }
            if (!this.verificarAtribuicao(atribuicao, pendentes) || pendentes.isEmpty()) {
                return;
            }
        }
        pendentes.values().forEach(variavel -> this.relator.reportar(variavel.nome(),
                "Instante global nunca recebe valor em minya: " + variavel.nome().texto()));
    }

    // Os instantes globais sem inicializador, pelo símbolo de cada declaração.
    private Map<Simbolo, Variavel> instantesAdiados(Programa programa) {
        Map<Simbolo, Variavel> pendentes = new LinkedHashMap<>();
        for (Declaracao global : programa.globais()) {
            if (global instanceof Variavel variavel && instante(variavel) && variavel.inicializador().isEmpty()) {
                this.nomes.simboloDe(variavel).ifPresent(simbolo -> pendentes.put(simbolo, variavel));
            }
        }
        return pendentes;
    }

    private static boolean instante(Variavel variavel) {
        return variavel.tipo() instanceof TipoSimples simples && simples.base() == TipoSimples.Base.INSTANTE;
    }

    // O valor é avaliado antes da escrita: o destino ainda está pendente enquanto se confere o valor.
    // Devolve false se o destino é um nome sem vínculo: sem saber o que ele é, a sequência não pode
    // ser julgada (o nome já é erro da passada de nomes), então a verificação para sem mais mensagens.
    private boolean verificarAtribuicao(Atribuicao atribuicao, Map<Simbolo, Variavel> pendentes) {
        List<No> lidos = new ArrayList<>(Percurso.nos(atribuicao.valor()));
        if (atribuicao.alvo() instanceof AcessoVetor acesso) {
            lidos.addAll(Percurso.nos(acesso.indice()));
        }
        this.usosProibidos(lidos, pendentes).forEach(this.relator::reportar);
        if (!(atribuicao.alvo() instanceof Nome destino)) {
            return true;
        }
        Optional<Simbolo> simbolo = this.nomes.simboloDe(destino);
        simbolo.ifPresent(pendentes::remove);
        return simbolo.isPresent();
    }

    // O primeiro item que não é atribuição quebra a sequência. Se ele já lê instante pendente ou
    // chama função, esses erros (mais específicos) bastam; senão, aponta a própria interrupção.
    private void interromper(ItemBloco item, Map<Simbolo, Variavel> pendentes) {
        List<Diagnostico> usos = this.usosProibidos(Percurso.nos(item), pendentes);
        if (!usos.isEmpty()) {
            usos.forEach(this.relator::reportar);
            return;
        }
        String nomesPendentes = pendentes.values().stream()
                .map(variavel -> variavel.nome().texto())
                .reduce((a, b) -> a + ", " + b)
                .orElse("");
        this.relator.reportar(item, "Instante global deve ser atribuído antes de qualquer outro comando de minya: "
                + nomesPendentes);
    }

    // Leitura de instante pendente e chamada de função do usuário. O destino de uma atribuição
    // é escrita, não leitura.
    private List<Diagnostico> usosProibidos(List<No> nos, Map<Simbolo, Variavel> pendentes) {
        Set<No> destinos = Collections.newSetFromMap(new IdentityHashMap<>());
        nos.stream()
                .filter(Atribuicao.class::isInstance)
                .map(Atribuicao.class::cast)
                .filter(atribuicao -> atribuicao.alvo() instanceof Nome)
                .forEach(atribuicao -> destinos.add(atribuicao.alvo()));
        List<Diagnostico> usos = new ArrayList<>();
        for (No no : nos) {
            if (no instanceof Chamada chamada) {
                usos.add(new Diagnostico(chamada.posicao(),
                        "Chamada de função do usuário antes de inicializar os instantes globais: "
                                + chamada.funcao().texto()));
            } else if (no instanceof Nome nome && !destinos.contains(nome) && this.pendente(nome, pendentes)) {
                usos.add(new Diagnostico(nome.posicao(),
                        "Instante global lido antes de ser inicializado: " + nome.texto()));
            }
        }
        return usos;
    }

    private boolean pendente(Nome nome, Map<Simbolo, Variavel> pendentes) {
        return this.nomes.simboloDe(nome).map(pendentes::containsKey).orElse(false);
    }
}
