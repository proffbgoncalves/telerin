package br.edu.iff.telerin.ast;

import static br.edu.iff.telerin.ast.Ast.em;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

// Monta à mão programas inteiros, como a Etapa 3 vai produzir a partir do parser.
class ProgramaCompletoTest {

    @Test
    void exemploDoRepositorio() {
        // hauda cava {}
        // minya cava { minya_lambë 9600; }
        // vola cava { ela pet_lanca "Ola"; ela lúmë_dammë lúmë(1, 1); }
        Programa programa = new Programa(em(1, 1), List.of(), List.of(), List.of(),
                new Bloco(em(2, 7), List.of(new InicioSerial(em(3, 5), new Inteiro(em(3, 18), "9600")))),
                new Bloco(em(5, 6), List.of(
                        new Impressao(em(6, 5), Impressao.Modo.IMPRIME_LINHA, Ast.texto("\"Ola\"")),
                        new Espera(em(7, 5), new Duracao(em(7, 22),
                                new Inteiro(em(7, 27), "1"), new Inteiro(em(7, 30), "1"))))));

        InicioSerial serial = assertInstanceOf(InicioSerial.class, programa.minya().itens().get(0));
        assertEquals(9600, serial.taxa().valor().intValueExact());
        assertEquals(2, programa.vola().itens().size());
    }

    @Test
    void funcaoComChamadaEVariavelGlobalSemValor() {
        // lúmë<lúmë_min> inicio;
        // car canat dobro(canat n) cava { auta n + n; }
        // minya cava { canat x = dobro(21); }
        Variavel instante = Ast.varSemValor(Ast.tipo(TipoSimples.Base.INSTANTE), "inicio");
        Funcao dobro = Ast.funcao(Ast.tipo(TipoSimples.Base.INTEIRO), "dobro",
                List.of(Ast.param(Ast.tipo(TipoSimples.Base.INTEIRO), "n")),
                Ast.bloco(Ast.retorna(Ast.soma(Ast.nome("n"), Ast.nome("n")))));
        Programa programa = Ast.programa(List.of(), List.of(instante), List.of(dobro),
                Ast.bloco(Ast.var(Ast.tipo(TipoSimples.Base.INTEIRO), "x", Ast.chama("dobro", Ast.num(21)))),
                Ast.bloco());

        assertEquals(Optional.empty(), ((Variavel) programa.globais().get(0)).inicializador());
        assertEquals("dobro", programa.funcoes().get(0).nome().texto());
        Variavel local = assertInstanceOf(Variavel.class, programa.minya().itens().get(0));
        Chamada chamada = assertInstanceOf(Chamada.class, local.inicializador().orElseThrow());
        assertEquals("dobro", chamada.funcao().texto());
    }

    @Test
    void recursoComValorInicialEEscritaNaPlaca() {
        // hauda cava { leper_car led = leper(13) : duimë; }
        // vola cava { ela car_duimë dammë han led; }
        Recurso led = Ast.recurso(TipoSimples.Base.SAIDA_DIGITAL, "led", Pino.Tipo.DIGITAL, "13", Ast.nivel(true));
        Programa programa = Ast.programa(List.of(led), List.of(), List.of(), Ast.bloco(),
                Ast.bloco(new EscritaRecurso(Ast.P, EscritaRecurso.Modo.DIGITAL, Ast.nivel(false),
                        Ast.nome("led"))));

        assertEquals(13, programa.recursos().get(0).pino().numero().valor().intValueExact());
        EscritaRecurso escrita = assertInstanceOf(EscritaRecurso.class, programa.vola().itens().get(0));
        assertEquals("led", escrita.recurso().texto());
    }

    @Test
    void lacoParaTemTodasAsPartesOpcionais() {
        // vola_delia (canat i = 0; i < 3; i = i + 1) cava { }   e   vola_delia (;;) cava { }
        Para completo = new Para(Ast.P,
                Optional.of(Ast.var(Ast.tipo(TipoSimples.Base.INTEIRO), "i", Ast.num(0))),
                Optional.of(Ast.bin(Binaria.Operador.MENOR, Ast.nome("i"), Ast.num(3))),
                Optional.of(Ast.atribui(Ast.nome("i"), Ast.soma(Ast.nome("i"), Ast.num(1)))),
                Ast.bloco());
        Para infinito = new Para(Ast.P, Optional.empty(), Optional.empty(), Optional.empty(), Ast.bloco());

        assertEquals(true, completo.inicio().isPresent());
        assertEquals(false, infinito.condicao().isPresent());
    }
}
