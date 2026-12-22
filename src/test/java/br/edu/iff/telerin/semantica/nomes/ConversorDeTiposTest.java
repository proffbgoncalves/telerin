package br.edu.iff.telerin.semantica.nomes;

import static br.edu.iff.telerin.ast.Ast.em;
import static br.edu.iff.telerin.ast.Ast.tipo;
import static br.edu.iff.telerin.ast.Ast.vetor;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.ast.Inteiro;
import br.edu.iff.telerin.ast.TipoEscrito;
import br.edu.iff.telerin.ast.TipoSimples;
import br.edu.iff.telerin.ast.TipoSimples.Base;
import br.edu.iff.telerin.ast.TipoVetor;
import br.edu.iff.telerin.semantica.Diagnostico;
import br.edu.iff.telerin.semantica.nomes.ConversorDeTipos.Uso;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.Capacidade;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipo.TipoRecurso;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import br.edu.iff.telerin.semantica.tipo.Vetor;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ConversorDeTiposTest {

    private final List<Diagnostico> problemas = new ArrayList<>();
    private final ConversorDeTipos conversor = new ConversorDeTipos(problemas::add);

    private TipoSemantico converter(TipoEscrito escrito, Uso uso) {
        return conversor.converter(escrito, uso);
    }

    private static final Set<Base> DADOS = EnumSet.of(Base.INTEIRO, Base.BYTE, Base.REAL, Base.LOGICO,
            Base.NIVEL, Base.DURACAO, Base.INSTANTE, Base.OPCIONAL);

    @Test
    void usaALarguraPadraoQuandoNaoHaLarguraEscrita() {
        assertEquals(TipoInteiro.CANAT, converter(tipo(Base.INTEIRO), Uso.VARIAVEL_LOCAL));
        assertEquals(TipoInteiro.CANAT_MIN, converter(tipo(Base.BYTE), Uso.VARIAVEL_LOCAL));
        assertTrue(problemas.isEmpty());
    }

    @Test
    void aceitaAsTresLarguras() {
        for (String largura : List.of("8", "16", "32")) {
            int w = Integer.parseInt(largura);
            assertEquals(new TipoInteiro(true, w), converter(tipo(Base.INTEIRO, largura), Uso.VARIAVEL_LOCAL));
            assertEquals(new TipoInteiro(false, w), converter(tipo(Base.BYTE, largura), Uso.VARIAVEL_LOCAL));
        }
        assertTrue(problemas.isEmpty());
    }

    @Test
    void larguraEmBinarioEHexadecimalTambemEValida() {
        assertEquals(new TipoInteiro(true, 16), converter(tipo(Base.INTEIRO, "0x10"), Uso.VARIAVEL_LOCAL));
        assertEquals(new TipoInteiro(true, 8), converter(tipo(Base.INTEIRO, "0b1000"), Uso.VARIAVEL_LOCAL));
        assertTrue(problemas.isEmpty());
    }

    @Test
    void larguraSeteEInvalida() {
        // Caso e06: canat_min<7> valor = 1;   o 7 está na coluna 15
        TipoSimples escrito = new TipoSimples(em(8, 5), Base.BYTE, Optional.of(new Inteiro(em(8, 15), "7")));

        TipoSemantico tipo = converter(escrito, Uso.VARIAVEL_LOCAL);

        assertEquals(Basico.ERRO, tipo);
        assertEquals(List.of(new Diagnostico(em(8, 15), "Largura inválida: 7")), problemas);
    }

    @Test
    void outrasLargurasInvalidasIncluindoAsAbsurdas() {
        for (String invalida : List.of("0", "1", "24", "64", "99999999999999999999")) {
            problemas.clear();
            assertEquals(Basico.ERRO, converter(tipo(Base.INTEIRO, invalida), Uso.PARAMETRO), invalida);
            assertEquals(1, problemas.size(), invalida);
            assertEquals("Largura inválida: " + invalida, problemas.get(0).mensagem());
        }
    }

    @Test
    void tiposSemParametrosViramOsBasicos() {
        assertEquals(Basico.REAL, converter(tipo(Base.REAL), Uso.VARIAVEL_LOCAL));
        assertEquals(Basico.LOGICO, converter(tipo(Base.LOGICO), Uso.VARIAVEL_LOCAL));
        assertEquals(Basico.NIVEL, converter(tipo(Base.NIVEL), Uso.VARIAVEL_LOCAL));
        assertEquals(Basico.DURACAO, converter(tipo(Base.DURACAO), Uso.VARIAVEL_LOCAL));
        assertEquals(Basico.INSTANTE, converter(tipo(Base.INSTANTE), Uso.VARIAVEL_LOCAL));
        assertEquals(Basico.OPCIONAL, converter(tipo(Base.OPCIONAL), Uso.VARIAVEL_LOCAL));
        assertEquals(Basico.TEXTO, converter(tipo(Base.TEXTO), Uso.CONSTANTE));
        assertEquals(Basico.VAZIO, converter(tipo(Base.VAZIO), Uso.RETORNO));
        assertTrue(problemas.isEmpty());
    }

    @Test
    void tiposDeRecursoViramACapacidadeCorrespondente() {
        assertEquals(new TipoRecurso(Capacidade.SAIDA_DIGITAL), converter(tipo(Base.SAIDA_DIGITAL), Uso.PARAMETRO));
        assertEquals(new TipoRecurso(Capacidade.ENTRADA_DIGITAL), converter(tipo(Base.ENTRADA_DIGITAL), Uso.PARAMETRO));
        assertEquals(new TipoRecurso(Capacidade.ENTRADA_PULLUP), converter(tipo(Base.ENTRADA_PULLUP), Uso.PARAMETRO));
        assertEquals(new TipoRecurso(Capacidade.ENTRADA_ANALOGICA),
                converter(tipo(Base.ENTRADA_ANALOGICA), Uso.PARAMETRO));
        assertEquals(new TipoRecurso(Capacidade.SAIDA_PWM), converter(tipo(Base.SAIDA_PWM), Uso.PARAMETRO));
        assertTrue(problemas.isEmpty());
    }

    @Test
    void capacidadeSoExisteParaTiposDeRecurso() {
        assertEquals(Capacidade.SAIDA_PWM, ConversorDeTipos.capacidade(Base.SAIDA_PWM));
        assertThrows(IllegalArgumentException.class, () -> ConversorDeTipos.capacidade(Base.INTEIRO));
    }

    // ---- o que cada lugar admite ----

    private Set<Base> aceitosEm(Uso uso) {
        Set<Base> aceitos = EnumSet.noneOf(Base.class);
        for (Base base : Base.values()) {
            int antes = problemas.size();
            TipoSemantico resultado = converter(tipo(base), uso);
            if (!resultado.erro()) {
                aceitos.add(base);
            } else {
                assertEquals(antes + 1, problemas.size(), "uma mensagem só para " + base + " em " + uso);
            }
        }
        return aceitos;
    }

    @Test
    void cadaUsoAdmiteSeuConjuntoDeTipos() {
        Set<Base> recursos = EnumSet.of(Base.SAIDA_DIGITAL, Base.ENTRADA_DIGITAL, Base.ENTRADA_PULLUP,
                Base.ENTRADA_ANALOGICA, Base.SAIDA_PWM);
        Map<Uso, Set<Base>> esperado = new EnumMap<>(Uso.class);
        esperado.put(Uso.VARIAVEL_LOCAL, DADOS);
        Set<Base> global = EnumSet.copyOf(DADOS);
        global.remove(Base.OPCIONAL);
        esperado.put(Uso.VARIAVEL_GLOBAL, global);
        Set<Base> constante = EnumSet.copyOf(global);
        constante.add(Base.TEXTO);
        esperado.put(Uso.CONSTANTE, constante);
        Set<Base> parametro = EnumSet.copyOf(DADOS);
        parametro.addAll(recursos);
        esperado.put(Uso.PARAMETRO, parametro);
        Set<Base> retorno = EnumSet.copyOf(DADOS);
        retorno.add(Base.VAZIO);
        esperado.put(Uso.RETORNO, retorno);
        esperado.put(Uso.ELEMENTO_DE_VETOR, EnumSet.of(Base.INTEIRO, Base.BYTE, Base.REAL, Base.LOGICO, Base.NIVEL));

        for (Uso uso : Uso.values()) {
            assertEquals(esperado.get(uso), aceitosEm(uso), uso.name());
        }
    }

    @Test
    void abaCarNaoServeParaVariavel() {
        // Caso e18: aba_car nada = 1;   o tipo está na coluna 5
        TipoSimples escrito = tipo(em(8, 5), Base.VAZIO);

        assertEquals(Basico.ERRO, converter(escrito, Uso.VARIAVEL_LOCAL));
        assertEquals(List.of(new Diagnostico(em(8, 5), "Tipo inválido para variável: aba_car")), problemas);
    }

    @Test
    void opcionalGlobalEInvalido() {
        // Caso e21: mapa_min recebido;
        TipoSimples escrito = tipo(em(3, 1), Base.OPCIONAL);

        assertEquals(Basico.ERRO, converter(escrito, Uso.VARIAVEL_GLOBAL));
        assertEquals(List.of(new Diagnostico(em(3, 1), "Tipo inválido para variável global: mapa_min")), problemas);
    }

    @Test
    void textoSoServeParaConstante() {
        converter(tipo(Base.TEXTO), Uso.CONSTANTE);
        assertTrue(problemas.isEmpty());

        converter(tipo(Base.TEXTO), Uso.VARIAVEL_GLOBAL);
        converter(tipo(Base.TEXTO), Uso.VARIAVEL_LOCAL);
        converter(tipo(Base.TEXTO), Uso.PARAMETRO);
        converter(tipo(Base.TEXTO), Uso.RETORNO);
        assertEquals(List.of(
                "Tipo inválido para variável global: lambë",
                "Tipo inválido para variável: lambë",
                "Tipo inválido para parâmetro: lambë",
                "Tipo inválido para retorno: lambë"),
                problemas.stream().map(Diagnostico::mensagem).toList());
    }

    @Test
    void recursoNaoServeParaVariavelNemRetorno() {
        converter(tipo(Base.SAIDA_DIGITAL), Uso.VARIAVEL_LOCAL);
        converter(tipo(Base.SAIDA_PWM), Uso.RETORNO);

        assertEquals(List.of("Tipo inválido para variável: leper_car", "Tipo inválido para retorno: duinë_car"),
                problemas.stream().map(Diagnostico::mensagem).toList());
    }

    // ---- vetores ----

    @Test
    void vetorValidoCarregaElementoETamanho() {
        assertEquals(new Vetor(TipoInteiro.CANAT_MIN, 3), converter(vetor(Base.BYTE, "3"), Uso.VARIAVEL_LOCAL));
        assertEquals(new Vetor(Basico.REAL, 1), converter(vetor(Base.REAL, "1"), Uso.PARAMETRO));
        assertEquals(new Vetor(Basico.LOGICO, 256), converter(vetor(Base.LOGICO, "256"), Uso.RETORNO));
        assertEquals(new Vetor(Basico.NIVEL, 2), converter(vetor(Base.NIVEL, "2"), Uso.CONSTANTE));
        assertTrue(problemas.isEmpty());
    }

    @Test
    void tamanhoDeVetorFicaEntre1e256() {
        for (String invalido : List.of("0", "257", "1000", "99999999999999999999")) {
            problemas.clear();
            assertEquals(Basico.ERRO, converter(vetor(Base.BYTE, invalido), Uso.VARIAVEL_LOCAL), invalido);
            assertEquals(1, problemas.size(), invalido);
            assertEquals("Tamanho de vetor inválido: " + invalido, problemas.get(0).mensagem());
        }
    }

    @Test
    void oErroDeTamanhoApontaParaONumeral() {
        // [canat_min; 0] v = ...;   o 0 está na coluna 15
        TipoVetor escrito = new TipoVetor(em(4, 5), tipo(em(4, 6), Base.BYTE), new Inteiro(em(4, 18), "0"));

        converter(escrito, Uso.VARIAVEL_LOCAL);

        assertEquals(em(4, 18), problemas.get(0).posicao());
    }

    @Test
    void elementoInvalidoNoVetor() {
        assertEquals(Basico.ERRO, converter(vetor(Base.TEXTO, "2"), Uso.VARIAVEL_LOCAL));
        assertEquals(Basico.ERRO, converter(vetor(Base.VAZIO, "2"), Uso.VARIAVEL_LOCAL));
        assertEquals(Basico.ERRO, converter(vetor(Base.DURACAO, "2"), Uso.VARIAVEL_LOCAL));
        assertEquals(Basico.ERRO, converter(vetor(Base.SAIDA_DIGITAL, "2"), Uso.PARAMETRO));

        assertEquals(List.of(
                "Tipo inválido para elemento de vetor: lambë",
                "Tipo inválido para elemento de vetor: aba_car",
                "Tipo inválido para elemento de vetor: lúmë",
                "Tipo inválido para elemento de vetor: leper_car"),
                problemas.stream().map(Diagnostico::mensagem).toList());
    }

    @Test
    void elementoComLarguraInvalidaReportaSoALargura() {
        TipoVetor escrito = new TipoVetor(em(1, 1),
                new TipoSimples(em(1, 2), Base.INTEIRO, Optional.of(new Inteiro(em(1, 9), "7"))),
                new Inteiro(em(1, 13), "3"));

        assertEquals(Basico.ERRO, converter(escrito, Uso.VARIAVEL_LOCAL));
        assertEquals(List.of("Largura inválida: 7"), problemas.stream().map(Diagnostico::mensagem).toList());
    }

    @Test
    void elementoETamanhoInvalidosSaoDoisErrosIndependentes() {
        converter(vetor(Base.TEXTO, "0"), Uso.VARIAVEL_LOCAL);

        assertEquals(2, problemas.size());
    }

    @Test
    void vetorNaoServeParaTudo() {
        // Vetores servem para variável, constante, parâmetro e retorno; tamanho e elemento já validados.
        for (Uso uso : List.of(Uso.VARIAVEL_GLOBAL, Uso.VARIAVEL_LOCAL, Uso.CONSTANTE, Uso.PARAMETRO, Uso.RETORNO)) {
            assertEquals(new Vetor(TipoInteiro.CANAT, 2), converter(vetor(Base.INTEIRO, "2"), uso), uso.name());
        }
        assertTrue(problemas.isEmpty());
    }
}
