package br.edu.iff.telerin.geracao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.Fonte;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class NomesTest {

    private static Nomes globais(String... nomes) {
        return new Nomes(Fonte.ri("hauda cava { }",
                Stream.of(nomes).map(nome -> "canat " + nome + " = 1;").collect(Collectors.joining(" ")),
                "minya cava { }  vola cava { }"));
    }

    @Test
    void nomeQueServeEmCppNaoMuda() {
        Nomes nomes = globais("led", "LIMITE", "x", "calma_1", "valor");
        for (String nome : List.of("led", "LIMITE", "x", "calma_1", "valor")) {
            assertEquals(nome, nomes.de(nome));
        }
    }

    @Test
    void acentosELetrasDeForaDoAsciiSaoTrocados() {
        Nomes nomes = globais("ação", "þarma", "π", "_oculto", "a__b");
        assertEquals("acao", nomes.de("ação"));
        assertEquals("tharma", nomes.de("þarma"));
        assertEquals("u3c0", nomes.de("π"));
        assertEquals("n_oculto", nomes.de("_oculto"));
        assertEquals("a_b", nomes.de("a__b"));
    }

    @Test
    void nomeDecompostoEOMesmoNome() {
        assertEquals("cafe", globais("café").de("cafe\u0301"));
    }

    @Test
    void palavrasDeCppEDoArduinoSaoDesviadas() {
        Nomes nomes = globais("while", "delay", "HIGH", "min", "setup", "B1", "PORTA", "index", "y1", "Serial");
        for (String nome : List.of("while", "delay", "HIGH", "min", "setup", "B1", "PORTA", "index", "y1", "Serial")) {
            assertEquals(nome + "_1", nomes.de(nome));
        }
    }

    // As listas abaixo estão escritas aqui, e não lidas de nomes_reservados.txt: uma linha apagada do
    // arquivo precisa derrubar um teste.
    private static final List<String> PALAVRAS_CPP11 = List.of("alignas", "alignof", "asm", "auto", "bool",
            "break", "case", "catch", "char", "char16_t", "char32_t", "class", "const", "constexpr", "const_cast",
            "continue", "decltype", "default", "delete", "do", "double", "dynamic_cast", "else", "enum",
            "explicit", "export", "extern", "false", "float", "for", "friend", "goto", "if", "inline", "int",
            "long", "mutable", "namespace", "new", "noexcept", "nullptr", "operator", "private", "protected",
            "public", "register", "reinterpret_cast", "return", "short", "signed", "sizeof", "static",
            "static_assert", "static_cast", "struct", "switch", "template", "this", "thread_local", "throw",
            "true", "try", "typedef", "typeid", "typename", "union", "unsigned", "using", "virtual", "void",
            "volatile", "wchar_t", "while",
            // grafias alternativas dos operadores
            "and", "and_eq", "bitand", "bitor", "compl", "not", "not_eq", "or", "or_eq", "xor", "xor_eq");

    private static final List<String> NOMES_DO_ARDUINO = List.of("HIGH", "LOW", "INPUT", "OUTPUT",
            "INPUT_PULLUP", "LED_BUILTIN", "PI", "abs", "min", "max", "bit", "word", "byte", "boolean", "Serial",
            "setup", "loop", "main", "yield", "F", "pinMode", "digitalWrite", "digitalRead", "analogWrite",
            "analogRead", "millis", "delay", "uint8_t", "int32_t", "uint32_t", "PORTB", "DDRB", "TCCR1A", "SREG",
            "A0", "A1", "A2", "A3", "A4", "A5", "A6", "A7", "A8", "A9", "A10", "A11", "A12", "A13", "A14", "A15");

    // A guarda de telerin_rt.h e o que o core define fora de Arduino.h: serialEvent seria chamada
    // pelo core depois de cada loop, setupUSB antes de setup; as globais repetiriam um símbolo.
    private static final List<String> NOMES_DO_SUPORTE_E_DO_CORE = List.of("TELERIN_RT_H", "serialEvent",
            "serialEvent1", "serialEvent2", "serialEvent3", "setupUSB", "initVariant", "Serial0_available",
            "timer0_millis", "timer0_overflow_count", "analog_reference");

    private static void assertDesviados(List<String> origem) {
        Nomes nomes = globais(origem.toArray(String[]::new));
        List<String> intactos = origem.stream().filter(nome -> !nomes.de(nome).equals(nome + "_1")).toList();
        assertEquals(List.of(), intactos, "nomes que deviam receber _1");
    }

    @Test
    void todaPalavraReservadaDeCpp11EDesviada() {
        assertDesviados(PALAVRAS_CPP11);
    }

    @Test
    void macrosEFuncoesDoArduinoSaoDesviadas() {
        assertDesviados(NOMES_DO_ARDUINO);
    }

    @Test
    void nomesDoSuporteEDoCoreSaoDesviados() {
        assertDesviados(NOMES_DO_SUPORTE_E_DO_CORE);
    }

    @Test
    void funcaoComNomeDeGanchoDoCoreEDesviada() {
        Nomes nomes = new Nomes(Fonte.ri("hauda cava { }", "car aba_car serialEvent() cava { }",
                "car aba_car setupUSB() cava { }", "minya cava { }  vola cava { }"));
        assertEquals("serialEvent_1", nomes.de("serialEvent"));
        assertEquals("setupUSB_1", nomes.de("setupUSB"));
    }

    @Test
    void doisNomesSemAcentoIguaisRecebemNumeros() {
        Nomes nomes = globais("lúz", "lûz", "lùz");
        assertEquals(List.of("luz", "luz_1", "luz_2"), Stream.of("lúz", "lûz", "lùz").map(nomes::de).toList());
    }

    @Test
    void nomeQueSoFicaReservadoSemOAcentoTambemEDesviado() {
        Nomes nomes = globais("délay", "clâss", "tél_falha", "TÉL_X");
        assertEquals("delay_1", nomes.de("délay"));
        assertEquals("class_1", nomes.de("clâss"));
        assertEquals("n_tel_falha", nomes.de("tél_falha"));
        assertEquals("n_TEL_X", nomes.de("TÉL_X"));
    }

    @Test
    void prefixoDoGeradorFicaReservado() {
        Nomes nomes = globais("tel_soma", "TEL_I_RANGE", "tel_t1");
        assertEquals("n_tel_soma", nomes.de("tel_soma"));
        assertEquals("n_TEL_I_RANGE", nomes.de("TEL_I_RANGE"));
        assertEquals("n_tel_t1", nomes.de("tel_t1"));
    }

    @Test
    void nomesDiferentesNuncaColidem() {
        // 'acao' já serve e fica como está, mesmo declarado por último
        List<String> origem = List.of("ação", "açao", "acão", "acao_1", "delay", "delay_1", "acao");
        Nomes nomes = globais(origem.toArray(String[]::new));
        assertEquals("acao", nomes.de("acao"));
        assertEquals("delay_1", nomes.de("delay_1"));
        List<String> cpp = origem.stream().map(nomes::de).toList();
        assertEquals(origem.size(), new HashSet<>(cpp).size(), cpp.toString());
        assertTrue(cpp.stream().allMatch(nome -> nome.matches("[A-Za-z][A-Za-z0-9_]*")), cpp.toString());
    }

    @Test
    void locaisParametrosEFuncoesTambemEntram() {
        Nomes nomes = new Nomes(Fonte.ri("hauda cava { leper_car saída = leper(13) : dammë; }",
                "car canat função(canat número) cava { né_cava né cava { canat índice = 1; auta índice; } auta número; }",
                "minya cava { minya_lambë 9600; }  vola cava { né_cava mapa han bits cava { } }"));
        assertEquals("saida", nomes.de("saída"));
        assertEquals("funcao", nomes.de("função"));
        assertEquals("numero", nomes.de("número"));
        assertEquals("indice", nomes.de("índice"));
        assertEquals("bits", nomes.de("bits"));
    }
}
