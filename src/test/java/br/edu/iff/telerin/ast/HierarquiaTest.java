package br.edu.iff.telerin.ast;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class HierarquiaTest {

    // Uma instância de cada nó concreto: o que a gramática consegue produzir.
    private static List<No> amostras() {
        Nome x = Ast.nome("x");
        Bloco vazio = Ast.bloco();
        Chamada chamada = Ast.chama("f", Ast.num(1));
        Inteiro n = new Inteiro(Ast.P, "8");
        TipoSimples inteiro = Ast.tipo(TipoSimples.Base.INTEIRO);
        return List.of(
                Ast.programaVazio(),
                Ast.recurso(TipoSimples.Base.SAIDA_DIGITAL, "led", Pino.Tipo.DIGITAL, "13"),
                new Pino(Ast.P, Pino.Tipo.ANALOGICO, n),
                Ast.param(inteiro, "p"),
                Ast.funcao(inteiro, "f", List.of(), vazio),
                vazio,
                new Caso(Ast.P, Ast.num(1), vazio),
                n,
                Ast.id("x"),
                Ast.var(inteiro, "v", Ast.num(1)),
                Ast.constante(inteiro, "c", Ast.num(1)),
                inteiro,
                Ast.vetor(TipoSimples.Base.BYTE, "3"),
                Ast.atribui(x, Ast.num(1)),
                new Impressao(Ast.P, Impressao.Modo.IMPRIME, Ast.num(1)),
                new Espera(Ast.P, new Duracao(Ast.P, n, n)),
                new EscritaRecurso(Ast.P, EscritaRecurso.Modo.DIGITAL, Ast.nivel(true), x),
                Ast.ela(chamada),
                new InicioSerial(Ast.P, new Inteiro(Ast.P, "9600")),
                new Condicional(Ast.P, Ast.logico(true), Optional.of(Ast.id("v")), vazio, Optional.of(vazio)),
                new Selecao(Ast.P, x, List.of(new Caso(Ast.P, Ast.num(1), vazio)), Optional.of(vazio)),
                new Enquanto(Ast.P, Ast.logico(true), vazio),
                new Para(Ast.P, Optional.empty(), Optional.empty(), Optional.empty(), vazio),
                new Faca(Ast.P, vazio, Ast.logico(true)),
                new Contado(Ast.P, Ast.num(3), vazio),
                new Interrupcao(Ast.P),
                new Continuacao(Ast.P),
                Ast.retorna(),
                Ast.num(1),
                x,
                Ast.indice("v", Ast.num(0)),
                new Unaria(Ast.P, Unaria.Operador.NEGACAO_LOGICA, Ast.logico(true)),
                Ast.soma(Ast.num(1), Ast.num(2)),
                chamada,
                new Conversao(Ast.P, Ast.tipo(TipoSimples.Base.REAL), Ast.num(1)),
                new OperacaoBits(Ast.P, OperacaoBits.Operador.COMPLEMENTO, n, Ast.num(1), Optional.empty()),
                new Duracao(Ast.P, new Inteiro(Ast.P, "1"), new Inteiro(Ast.P, "2")),
                new Leitura(Ast.P, Leitura.Tipo.RELOGIO, Optional.empty()),
                new ListaVetor(Ast.P, List.of(Ast.num(1))));
    }

    // Os nós concretos alcançáveis a partir de uma interface selada.
    private static Set<String> folhas(Class<?> tipo) {
        if (tipo.isSealed()) {
            return Stream.of(tipo.getPermittedSubclasses())
                    .flatMap(sub -> folhas(sub).stream())
                    .collect(Collectors.toCollection(TreeSet::new));
        }
        return new TreeSet<>(Set.of(tipo.getSimpleName()));
    }

    @Test
    void asAmostrasCobremTodosOsNosDaHierarquia() {
        Set<String> esperados = new TreeSet<>();
        for (Class<?> raiz : List.of(ItemBloco.class, Expressao.class, TipoEscrito.class, InicioPara.class)) {
            esperados.addAll(folhas(raiz));
        }
        // Nós que não pertencem a nenhuma hierarquia selada.
        esperados.addAll(Set.of("Programa", "Recurso", "Pino", "Parametro", "Funcao", "Bloco", "Caso",
                "Inteiro", "Identificador"));

        Set<String> amostrados = amostras().stream()
                .map(no -> no.getClass().getSimpleName())
                .collect(Collectors.toCollection(TreeSet::new));

        assertEquals(esperados, amostrados);
    }

    // Sem 'default': se alguém criar um nó e esquecer de listá-lo, este teste deixa de compilar.
    private static String expressao(Expressao e) {
        return switch (e) {
            case Nome n -> "nome";
            case AcessoVetor a -> "acesso";
            case Literal l -> "literal";
            case Unaria u -> "unaria";
            case Binaria b -> "binaria";
            case Chamada c -> "chamada";
            case Conversao c -> "conversao";
            case OperacaoBits o -> "bits";
            case Duracao d -> "duracao";
            case Leitura l -> "leitura";
            case ListaVetor l -> "lista";
        };
    }

    private static String item(ItemBloco i) {
        return switch (i) {
            case Variavel v -> "variavel";
            case Constante c -> "constante";
            case Atribuicao a -> "atribuicao";
            case Impressao p -> "impressao";
            case Espera e -> "espera";
            case EscritaRecurso e -> "escrita";
            case ComandoChamada c -> "chamada";
            case InicioSerial s -> "serial";
            case Condicional c -> "condicional";
            case Selecao s -> "selecao";
            case Enquanto e -> "enquanto";
            case Para p -> "para";
            case Faca f -> "faca";
            case Contado c -> "contado";
            case Interrupcao i2 -> "interrupcao";
            case Continuacao c -> "continuacao";
            case Retorno r -> "retorno";
        };
    }

    private static String tipo(TipoEscrito t) {
        return switch (t) {
            case TipoSimples s -> "simples";
            case TipoVetor v -> "vetor";
        };
    }

    @Test
    void oSwitchSobreAHierarquiaSeladaEExaustivo() {
        for (No no : amostras()) {
            switch (no) {
                case Expressao e -> assertFalse(expressao(e).isEmpty());
                case ItemBloco i -> assertFalse(item(i).isEmpty());
                case TipoEscrito t -> assertFalse(tipo(t).isEmpty());
                default -> { }
            }
        }
    }

    @Test
    void aAstNaoDependeDoAntlr() throws IOException {
        Path pacote = Path.of("src", "main", "java", "br", "edu", "iff", "telerin", "ast");
        try (Stream<Path> arquivos = Files.list(pacote)) {
            List<String> infratores = arquivos
                    .filter(a -> a.toString().endsWith(".java"))
                    .filter(a -> leitura(a).contains("org.antlr"))
                    .map(a -> a.getFileName().toString())
                    .toList();
            assertEquals(List.of(), infratores);
        }
    }

    private static String leitura(Path arquivo) {
        try {
            return Files.readString(arquivo, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
