package br.edu.iff.telerin.semantica.nomes;

import static br.edu.iff.telerin.ast.Ast.bloco;
import static br.edu.iff.telerin.ast.Ast.em;
import static br.edu.iff.telerin.ast.Ast.id;
import static br.edu.iff.telerin.ast.Ast.num;
import static br.edu.iff.telerin.ast.Ast.param;
import static br.edu.iff.telerin.ast.Ast.tipo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.iff.telerin.ast.Ast;
import br.edu.iff.telerin.ast.Constante;
import br.edu.iff.telerin.ast.Declaracao;
import br.edu.iff.telerin.ast.Funcao;
import br.edu.iff.telerin.ast.Inteiro;
import br.edu.iff.telerin.ast.Parametro;
import br.edu.iff.telerin.ast.Pino;
import br.edu.iff.telerin.ast.Programa;
import br.edu.iff.telerin.ast.Recurso;
import br.edu.iff.telerin.ast.TipoSimples.Base;
import br.edu.iff.telerin.ast.Variavel;
import br.edu.iff.telerin.semantica.Diagnostico;
import br.edu.iff.telerin.semantica.simbolo.Simbolo;
import br.edu.iff.telerin.semantica.simbolo.Simbolo.Categoria;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.Capacidade;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipo.TipoRecurso;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ResolvedorNomesTest {

    private static Programa programa(List<Recurso> recursos, List<Declaracao> globais, List<Funcao> funcoes) {
        return Ast.programa(recursos, globais, funcoes, bloco(), bloco());
    }

    private static Programa comGlobais(Declaracao... globais) {
        return programa(List.of(), List.of(globais), List.of());
    }

    // canat nome = 0; com o nome na posição dada
    private static Variavel variavel(int linha, int coluna, String nome) {
        return new Variavel(em(linha, 1), tipo(Base.INTEIRO), id(em(linha, coluna), nome), Optional.of(num(0)));
    }

    private static Funcao funcao(int linha, int coluna, String nome) {
        return new Funcao(em(linha, 1), tipo(Base.VAZIO), id(em(linha, coluna), nome), List.of(), bloco());
    }

    private static Recurso recurso(int linha, int coluna, String nome) {
        return new Recurso(em(linha, 1), tipo(Base.SAIDA_DIGITAL), id(em(linha, coluna), nome),
                new Pino(em(linha, 20), Pino.Tipo.DIGITAL, new Inteiro(em(linha, 26), "13")),
                Optional.empty());
    }

    private static List<String> mensagens(ResultadoNomes resultado) {
        return resultado.problemas().stream().map(Diagnostico::mensagem).toList();
    }

    @Test
    void programaSemDeclaracoesNaoTemProblemas() {
        ResultadoNomes resultado = ResolvedorNomes.resolver(Ast.programaVazio());

        assertTrue(resultado.semErrosDeNomes());
        assertTrue(resultado.vinculos().isEmpty());
    }

    @Test
    void rejeitaProgramaNulo() {
        assertThrows(NullPointerException.class, () -> ResolvedorNomes.resolver(null));
    }

    // ---- símbolos de cada tipo de declaração ----

    @Test
    void cadaDeclaracaoGlobalGanhaSeuSimbolo() {
        Recurso led = Ast.recurso(Base.SAIDA_DIGITAL, "led", Pino.Tipo.DIGITAL, "13");
        Constante limite = Ast.constante(tipo(Base.BYTE), "limite", num(10));
        Variavel contador = Ast.var(tipo(Base.INTEIRO, "16"), "contador", num(0));
        Funcao dobro = Ast.funcao(tipo(Base.INTEIRO), "dobro", List.of(param(tipo(Base.INTEIRO), "n")), bloco());
        Funcao avisa = Ast.funcao(tipo(Base.VAZIO), "avisa", List.of(), bloco());

        ResultadoNomes resultado = ResolvedorNomes.resolver(
                programa(List.of(led), List.of(limite, contador), List.of(dobro, avisa)));

        assertTrue(resultado.semErrosDeNomes(), resultado.problemas().toString());
        Simbolo sLed = resultado.simboloDe(led).orElseThrow();
        assertEquals(Categoria.RECURSO, sLed.categoria());
        assertEquals(new TipoRecurso(Capacidade.SAIDA_DIGITAL), sLed.tipo());
        Simbolo sLimite = resultado.simboloDe(limite).orElseThrow();
        assertEquals(Categoria.CONSTANTE, sLimite.categoria());
        assertEquals(TipoInteiro.CANAT_MIN, sLimite.tipo());
        Simbolo sContador = resultado.simboloDe(contador).orElseThrow();
        assertEquals(Categoria.VARIAVEL, sContador.categoria());
        assertEquals(new TipoInteiro(true, 16), sContador.tipo());
        assertEquals("contador", sContador.nome());
        assertSame(contador, sContador.declaracao());
        assertEquals(Categoria.FUNCAO, resultado.simboloDe(dobro).orElseThrow().categoria());
        assertEquals(Categoria.PROCEDIMENTO, resultado.simboloDe(avisa).orElseThrow().categoria());
        assertEquals(Basico.VAZIO, resultado.simboloDe(avisa).orElseThrow().tipo());
    }

    // ---- assinaturas ----

    @Test
    void assinaturaGuardaParametrosNaOrdemEComTipos() {
        Parametro limite = param(tipo(Base.INTEIRO), "limite");
        Parametro ligado = param(tipo(Base.LOGICO), "ligado");
        Parametro vetor = param(Ast.vetor(Base.BYTE, "4"), "dados");
        Funcao funcao = Ast.funcao(tipo(Base.REAL), "calcula", List.of(limite, ligado, vetor), bloco());

        ResultadoNomes resultado = ResolvedorNomes.resolver(programa(List.of(), List.of(), List.of(funcao)));

        Simbolo assinatura = resultado.simboloDe(funcao).orElseThrow();
        assertEquals(Basico.REAL, assinatura.tipo());
        assertEquals(List.of("limite", "ligado", "dados"), assinatura.parametros().stream().map(Simbolo::nome).toList());
        assertEquals(TipoInteiro.CANAT, assinatura.parametros().get(0).tipo());
        assertEquals(Basico.LOGICO, assinatura.parametros().get(1).tipo());
        assertEquals("[canat_min; 4]", assinatura.parametros().get(2).tipo().toString());
        assertSame(limite, assinatura.parametros().get(0).declaracao());
        assertTrue(assinatura.parametros().stream().allMatch(p -> p.categoria() == Categoria.PARAMETRO));
    }

    @Test
    void oSimboloDoParametroTambemEstaLigadoAoNoDoParametro() {
        Parametro n = param(tipo(Base.INTEIRO), "n");
        Funcao funcao = Ast.funcao(tipo(Base.INTEIRO), "f", List.of(n), bloco());

        ResultadoNomes resultado = ResolvedorNomes.resolver(programa(List.of(), List.of(), List.of(funcao)));

        assertSame(resultado.simboloDe(funcao).orElseThrow().parametros().get(0), resultado.simboloDe(n).orElseThrow());
    }

    @Test
    void parametroDeRecursoTemCapacidadeEVirParametroDeRecurso() {
        Parametro saida = param(tipo(Base.SAIDA_PWM), "motor");
        Funcao funcao = Ast.funcao(tipo(Base.VAZIO), "acelera", List.of(saida), bloco());

        ResultadoNomes resultado = ResolvedorNomes.resolver(programa(List.of(), List.of(), List.of(funcao)));

        Simbolo motor = resultado.simboloDe(funcao).orElseThrow().parametros().get(0);
        assertTrue(resultado.semErrosDeNomes());
        assertEquals(Categoria.PARAMETRO_RECURSO, motor.categoria());
        assertEquals(new TipoRecurso(Capacidade.SAIDA_PWM), motor.tipo());
        assertTrue(motor.recurso());
    }

    @Test
    void simbolosGlobaisSaemNaOrdemDoArquivoSemPerderParametros() {
        Recurso led = Ast.recurso(Base.SAIDA_DIGITAL, "led", Pino.Tipo.DIGITAL, "13");
        Constante limite = Ast.constante(tipo(Base.BYTE), "limite", num(10));
        Variavel contador = Ast.var(tipo(Base.INTEIRO), "contador", num(0));
        Funcao primeira = Ast.funcao(tipo(Base.INTEIRO), "primeira", List.of(), bloco());
        Funcao segunda = Ast.funcao(tipo(Base.INTEIRO), "segunda", List.of(param(tipo(Base.INTEIRO), "x")), bloco());

        ResultadoNomes resultado = ResolvedorNomes.resolver(
                programa(List.of(led), List.of(limite, contador), List.of(primeira, segunda)));

        assertEquals(List.of("led", "limite", "contador", "primeira", "segunda"),
                resultado.simbolosGlobais().stream().map(Simbolo::nome).toList());
        assertEquals(1, resultado.simboloDe(segunda).orElseThrow().parametros().size());
    }

    @Test
    void duplicataNaoEntraNosSimbolosGlobais() {
        Variavel primeira = variavel(2, 7, "x");
        Variavel repetida = variavel(3, 7, "x");

        ResultadoNomes resultado = ResolvedorNomes.resolver(comGlobais(primeira, repetida));

        assertEquals(1, resultado.simbolosGlobais().size());
        assertSame(resultado.simboloDe(primeira).orElseThrow(), resultado.simbolosGlobais().get(0));
    }

    @Test
    void nomesIguaisAposNfcSaoDuplicata() {
        Variavel composta = variavel(2, 7, "caf\u00e9");
        Variavel decomposta = variavel(3, 7, "cafe\u0301");

        ResultadoNomes resultado = ResolvedorNomes.resolver(comGlobais(composta, decomposta));

        assertEquals(List.of(new Diagnostico(em(3, 7), "Declaração global duplicada: caf\u00e9")),
                resultado.problemas());
    }

    @Test
    void retornoEParametroInvalidosSaoReportadosNaAssinatura() {
        Funcao funcao = new Funcao(em(2, 1), tipo(em(2, 5), Base.TEXTO), id(em(2, 12), "f"),
                List.of(new Parametro(em(2, 14), tipo(em(2, 14), Base.VAZIO), id(em(2, 22), "p"))), bloco());

        ResultadoNomes resultado = ResolvedorNomes.resolver(programa(List.of(), List.of(), List.of(funcao)));

        assertEquals(List.of(
                new Diagnostico(em(2, 5), "Tipo inválido para retorno: lambë"),
                new Diagnostico(em(2, 14), "Tipo inválido para parâmetro: aba_car")), resultado.problemas());
        Simbolo assinatura = resultado.simboloDe(funcao).orElseThrow();
        assertEquals(Basico.ERRO, assinatura.tipo());
        assertEquals(Basico.ERRO, assinatura.parametros().get(0).tipo());
    }

    // ---- espaço de nomes global compartilhado ----

    @Test
    void duasGlobaisComOMesmoNomeSaoDuplicata() {
        Variavel primeira = variavel(3, 7, "x");
        Variavel segunda = variavel(4, 7, "x");

        ResultadoNomes resultado = ResolvedorNomes.resolver(comGlobais(primeira, segunda));

        assertEquals(List.of(new Diagnostico(em(4, 7), "Declaração global duplicada: x")), resultado.problemas());
    }

    @Test
    void globalEFuncaoDividemOMesmoEspaco() {
        ResultadoNomes resultado = ResolvedorNomes.resolver(
                programa(List.of(), List.of(variavel(3, 7, "soma")), List.of(funcao(5, 12, "soma"))));

        assertEquals(List.of(new Diagnostico(em(5, 12), "Declaração global duplicada: soma")), resultado.problemas());
    }

    @Test
    void recursoEGlobalDividemOMesmoEspaco() {
        ResultadoNomes resultado = ResolvedorNomes.resolver(
                programa(List.of(recurso(2, 11, "led")), List.of(variavel(4, 7, "led")), List.of()));

        assertEquals(List.of(new Diagnostico(em(4, 7), "Declaração global duplicada: led")), resultado.problemas());
    }

    @Test
    void duasFuncoesComOMesmoNomeSaoDuplicata() {
        ResultadoNomes resultado = ResolvedorNomes.resolver(
                programa(List.of(), List.of(), List.of(funcao(3, 14, "f"), funcao(6, 14, "f"))));

        assertEquals(List.of(new Diagnostico(em(6, 14), "Declaração global duplicada: f")), resultado.problemas());
    }

    @Test
    void daTerceiraDuplicataEmDianteCadaUmaGeraUmErro() {
        ResultadoNomes resultado = ResolvedorNomes.resolver(
                comGlobais(variavel(3, 7, "x"), variavel(4, 7, "x"), variavel(5, 7, "x")));

        assertEquals(List.of(em(4, 7), em(5, 7)), resultado.problemas().stream().map(Diagnostico::posicao).toList());
    }

    @Test
    void aDeclaracaoDuplicadaContinuaLigadaAUmSimboloProprio() {
        Variavel primeira = variavel(3, 7, "x");
        Variavel segunda = variavel(4, 7, "x");

        ResultadoNomes resultado = ResolvedorNomes.resolver(comGlobais(primeira, segunda));

        // O corpo de uma função duplicada ainda precisa de um símbolo para ser analisado.
        assertTrue(resultado.simboloDe(segunda).isPresent());
        assertNotSame(resultado.simboloDe(primeira).orElseThrow(), resultado.simboloDe(segunda).orElseThrow());
    }

    @Test
    void nosIguaisPorConteudoSaoDeclaracoesDistintas() {
        // Montadas do mesmo jeito (inclusive a posição), mas são duas declarações no programa.
        Constante a = Ast.constante(tipo(Base.INTEIRO), "c", num(1));
        Constante b = Ast.constante(tipo(Base.INTEIRO), "c", num(1));
        assertEquals(a, b);

        ResultadoNomes resultado = ResolvedorNomes.resolver(comGlobais(a, b));

        assertEquals(2, resultado.vinculos().size());
        assertEquals(1, resultado.problemas().size());
    }

    // ---- nomes reservados ----

    @Test
    void rejeitaNomeReservadoEmCadaTipoDeDeclaracao() {
        Recurso r = recurso(2, 11, "__led");
        Variavel v = variavel(4, 7, "__v");
        Funcao f = new Funcao(em(6, 1), tipo(Base.INTEIRO), id(em(6, 12), "__f"),
                List.of(new Parametro(em(6, 16), tipo(Base.INTEIRO), id(em(6, 22), "__p"))), bloco());

        ResultadoNomes resultado = ResolvedorNomes.resolver(programa(List.of(r), List.of(v), List.of(f)));

        assertEquals(List.of(
                new Diagnostico(em(2, 11), "Nome reservado: __led"),
                new Diagnostico(em(4, 7), "Nome reservado: __v"),
                new Diagnostico(em(6, 12), "Nome reservado: __f"),
                new Diagnostico(em(6, 22), "Nome reservado: __p")), resultado.problemas());
    }

    // ---- inicializador de globais ----

    @Test
    void opcionalGlobalEInvalido() {
        // Caso e21: mapa_min recebido;
        Variavel recebido = new Variavel(em(3, 1), tipo(em(3, 1), Base.OPCIONAL), id(em(3, 10), "recebido"),
                Optional.empty());

        ResultadoNomes resultado = ResolvedorNomes.resolver(comGlobais(recebido));

        // Uma mensagem só: o tipo inválido não gera de quebra "exige inicializador".
        assertEquals(List.of(new Diagnostico(em(3, 1), "Tipo inválido para variável global: mapa_min")),
                resultado.problemas());
    }

    @Test
    void globalSemValorInicialEErroExcetoInstante() {
        Variavel semValor = new Variavel(em(3, 1), tipo(Base.INTEIRO), id(em(3, 7), "x"), Optional.empty());

        ResultadoNomes resultado = ResolvedorNomes.resolver(comGlobais(semValor));

        assertEquals(List.of(new Diagnostico(em(3, 7), "Variável global exige inicializador: x")),
                resultado.problemas());
    }

    @Test
    void instanteGlobalNasceSemValor() {
        Variavel instante = new Variavel(em(3, 1), tipo(Base.INSTANTE), id(em(3, 16), "inicio"), Optional.empty());

        ResultadoNomes resultado = ResolvedorNomes.resolver(comGlobais(instante));

        assertTrue(resultado.semErrosDeNomes(), resultado.problemas().toString());
        assertEquals(Basico.INSTANTE, resultado.simboloDe(instante).orElseThrow().tipo());
    }

    @Test
    void instanteGlobalNaoAdmiteInicializador() {
        Variavel instante = new Variavel(em(3, 1), tipo(Base.INSTANTE), id(em(3, 16), "inicio"),
                Optional.of(Ast.num(0)));

        ResultadoNomes resultado = ResolvedorNomes.resolver(comGlobais(instante));

        assertEquals(List.of(new Diagnostico(em(3, 16), "Instante global não admite inicializador: inicio")),
                resultado.problemas());
    }

    @Test
    void constanteTextoEValidaMasVariavelTextoNao() {
        Constante mostrar = Ast.constante(tipo(Base.TEXTO), "mostrar", Ast.texto("\"Ola\""));
        Variavel texto = new Variavel(em(4, 1), tipo(em(4, 1), Base.TEXTO), id(em(4, 7), "t"),
                Optional.of(Ast.texto("\"x\"")));

        ResultadoNomes resultado = ResolvedorNomes.resolver(comGlobais(mostrar, texto));

        assertEquals(List.of("Tipo inválido para variável global: lambë"), mensagens(resultado));
        assertEquals(Basico.TEXTO, resultado.simboloDe(mostrar).orElseThrow().tipo());
    }

    // ---- resultado ----

    @Test
    void problemasSaemEmOrdemDePosicaoMesmoDeclaradosForaDeOrdem() {
        // Recursos vêm antes das globais e das funções na coleta, mas o relatório segue o arquivo.
        ResultadoNomes resultado = ResolvedorNomes.resolver(programa(
                List.of(recurso(9, 11, "__tarde")), List.of(variavel(2, 7, "__cedo")), List.of()));

        assertEquals(List.of(em(2, 7), em(9, 11)), resultado.problemas().stream().map(Diagnostico::posicao).toList());
    }

    @Test
    void naoGuardaEstadoEntreExecucoes() {
        Programa programa = comGlobais(variavel(3, 7, "x"), variavel(4, 7, "x"));

        ResultadoNomes primeira = ResolvedorNomes.resolver(programa);
        ResultadoNomes segunda = ResolvedorNomes.resolver(programa);

        assertEquals(primeira.problemas(), segunda.problemas());
        assertEquals(1, segunda.problemas().size());
        assertFalse(segunda.semErrosDeNomes());
    }
}
