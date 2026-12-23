package br.edu.iff.telerin.semantica.nomes;

import static java.util.Objects.requireNonNull;

import br.edu.iff.telerin.ast.No;
import br.edu.iff.telerin.semantica.Diagnostico;
import br.edu.iff.telerin.semantica.simbolo.Simbolo;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// O que a passada de nomes entrega à passada de tipos: o símbolo de cada declaração e de cada
// uso de nome, e os problemas encontrados. Imutável. Os nós são comparados por identidade:
// dois nós da AST podem ser iguais por conteúdo sem serem o mesmo ponto do programa.
//
// Chaves de vinculos: declaração = o nó da declaração (Recurso, Constante, Variavel, Funcao,
// Parametro; no vínculo do han, o Identificador); uso = o próprio Nome, inclusive o da chamada
// (Chamada.funcao()) e o do acesso a vetor.
//
// O construtor é público para os testes das passadas seguintes montarem o resultado à mão.
// Passe um IdentityHashMap: nós montados à mão com a mesma posição são iguais por conteúdo, e
// Map.of lança exceção e HashMap funde as entradas em silêncio.
public final class ResultadoNomes {

    private final Map<No, Simbolo> vinculos;
    private final List<Diagnostico> problemas;
    private final List<Simbolo> simbolosGlobais;

    public ResultadoNomes(Map<No, Simbolo> vinculos, List<Diagnostico> problemas) {
        this(vinculos, problemas, List.of());
    }

    public ResultadoNomes(Map<No, Simbolo> vinculos, List<Diagnostico> problemas,
                          List<Simbolo> simbolosGlobais) {
        requireNonNull(vinculos, "vinculos");
        this.vinculos = Collections.unmodifiableMap(new IdentityHashMap<>(vinculos));
        this.problemas = problemas.stream().sorted().toList();
        this.simbolosGlobais = List.copyOf(simbolosGlobais);
    }

    public static ResultadoNomes vazio() {
        return new ResultadoNomes(Map.of(), List.of());
    }

    // O símbolo declarado por um nó de declaração ou apontado por um nó de uso.
    public Optional<Simbolo> simboloDe(No no) {
        return Optional.ofNullable(this.vinculos.get(no));
    }

    public Map<No, Simbolo> vinculos() {
        return this.vinculos;
    }

    // Em ordem de posição no arquivo.
    public List<Diagnostico> problemas() {
        return this.problemas;
    }

    // Recursos, globais e funções na ordem do arquivo, sem as duplicatas (vale a primeira).
    // É o espaço global que cada função enxerga: a passada de corpos declara estes símbolos num
    // Escopo.global() e abre o escopo da função como filho dele.
    public List<Simbolo> simbolosGlobais() {
        return this.simbolosGlobais;
    }

    public boolean semErrosDeNomes() {
        return this.problemas.isEmpty();
    }
}
