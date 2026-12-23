package br.edu.iff.telerin.geracao;

import br.edu.iff.telerin.ri.Instrucao;
import br.edu.iff.telerin.ri.ProgramaRi;
import br.edu.iff.telerin.ri.Variavel;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

// Nome C++ de cada nome Telerin do programa. Nomes diferentes nunca viram o mesmo nome, e nenhum
// coincide com uma palavra de C++, com o que Arduino.h define (macros inclusive), com os símbolos
// que o core define fora dele (serialEvent, timer0_millis...), com a guarda de telerin_rt.h ou com
// o prefixo tel_, que é do gerador. Um nome que já serve em C++ não muda.
final class Nomes {

    private static final String RESERVADOS = "/arduino/nomes_reservados.txt";
    private static final String PREFIXO = "tel_";
    private static final Map<Integer, String> SEM_DECOMPOSICAO = Map.of(
            (int) 'þ', "th", (int) 'Þ', "Th", (int) 'ð', "d", (int) 'Ð', "D", (int) 'ø', "o", (int) 'Ø', "O",
            (int) 'æ', "ae", (int) 'Æ', "Ae", (int) 'ß', "ss", (int) 'œ', "oe");

    private final Set<String> reservados = lerReservados();
    private final Map<String, String> emCpp = new HashMap<>();
    private final Set<String> usados = new HashSet<>();

    Nomes(ProgramaRi programa) {
        Set<String> nomes = nomesDe(programa);
        // Quem já serve fica com o próprio nome; os outros é que se desviam dele.
        nomes.stream().filter(nome -> ascii(nome).equals(nome) && this.livre(nome))
                .forEach(nome -> this.registrar(nome, nome));
        nomes.stream().filter(nome -> !this.emCpp.containsKey(nome)).toList()
                .forEach(nome -> this.registrar(nome, this.desviar(ascii(nome))));
    }

    String de(Variavel variavel) {
        return variavel.especie() == Variavel.Especie.TEMPORARIO
                ? PREFIXO + "t" + variavel.nome() : this.de(variavel.nome());
    }

    String de(String nome) {
        String cpp = this.emCpp.get(nfc(nome));
        if (cpp == null) {
            throw new IllegalArgumentException("Nome fora do programa: " + nome);
        }
        return cpp;
    }

    private void registrar(String nome, String cpp) {
        this.emCpp.put(nome, cpp);
        this.usados.add(cpp);
    }

    private boolean livre(String cpp) {
        return !this.reservados.contains(cpp) && !this.usados.contains(cpp)
                && !cpp.toLowerCase(Locale.ROOT).startsWith(PREFIXO);
    }

    private String desviar(String base) {
        String inicio = base.toLowerCase(Locale.ROOT).startsWith(PREFIXO) ? "n_" + base : base;
        String candidato = inicio;
        for (int i = 1; !this.livre(candidato); i++) {
            candidato = inicio + (inicio.endsWith("_") ? "" : "_") + i;
        }
        return candidato;
    }

    // Tira os acentos; o que não tem equivalente vira o código Unicode. Sublinhado no começo e dois
    // seguidos são reservados em C++.
    static String ascii(String nome) {
        StringBuilder cpp = new StringBuilder();
        Normalizer.normalize(nome, Normalizer.Form.NFD).codePoints().forEach(c -> {
            if (c < 128) {
                cpp.appendCodePoint(c);
            } else if (SEM_DECOMPOSICAO.containsKey(c)) {
                cpp.append(SEM_DECOMPOSICAO.get(c));
            } else if (Character.getType(c) != Character.NON_SPACING_MARK) {
                cpp.append('u').append(Integer.toHexString(c));
            }
        });
        String unido = cpp.toString().replaceAll("_{2,}", "_");
        return unido.isEmpty() || unido.startsWith("_") ? "n" + unido : unido;
    }

    private static String nfc(String nome) {
        return Normalizer.normalize(nome, Normalizer.Form.NFC);
    }

    private static Set<String> nomesDe(ProgramaRi programa) {
        Set<String> nomes = new LinkedHashSet<>();
        programa.recursos().forEach(recurso -> incluir(recurso.variavel(), nomes));
        programa.globais().forEach(global -> incluir(global.variavel(), nomes));
        for (ProgramaRi.Funcao funcao : programa.funcoes()) {
            nomes.add(nfc(funcao.nome()));
            funcao.parametros().forEach(parametro -> incluir(parametro, nomes));
            incluirLocais(funcao.corpo(), nomes);
        }
        incluirLocais(programa.minya(), nomes);
        incluirLocais(programa.vola(), nomes);
        return nomes;
    }

    private static void incluirLocais(List<Instrucao> corpo, Set<String> nomes) {
        for (Instrucao passo : Passos.todos(corpo)) {
            if (passo instanceof Instrucao.Declara declara) {
                incluir(declara.variavel(), nomes);
            } else if (passo instanceof Instrucao.Calcula calcula) {
                incluir(calcula.destino(), nomes);
            }
        }
    }

    private static void incluir(Variavel variavel, Set<String> nomes) {
        if (variavel.especie() != Variavel.Especie.TEMPORARIO) {
            nomes.add(nfc(variavel.nome()));
        }
    }

    private static Set<String> lerReservados() {
        try (InputStream lista = Nomes.class.getResourceAsStream(RESERVADOS)) {
            if (lista == null) {
                throw new IllegalStateException("Recurso não encontrado: " + RESERVADOS);
            }
            return new String(lista.readAllBytes(), StandardCharsets.UTF_8).lines()
                    .filter(linha -> !linha.startsWith("#")).collect(Collectors.toSet());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
