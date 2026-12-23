package br.edu.iff.telerin.ri;

import br.edu.iff.telerin.ast.AcessoVetor;
import br.edu.iff.telerin.ast.Atribuicao;
import br.edu.iff.telerin.ast.Binaria;
import br.edu.iff.telerin.ast.Bloco;
import br.edu.iff.telerin.ast.Caso;
import br.edu.iff.telerin.ast.ComandoChamada;
import br.edu.iff.telerin.ast.ComandoSimples;
import br.edu.iff.telerin.ast.Condicional;
import br.edu.iff.telerin.ast.Constante;
import br.edu.iff.telerin.ast.Contado;
import br.edu.iff.telerin.ast.Continuacao;
import br.edu.iff.telerin.ast.Enquanto;
import br.edu.iff.telerin.ast.EscritaRecurso;
import br.edu.iff.telerin.ast.Espera;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.ast.Faca;
import br.edu.iff.telerin.ast.Impressao;
import br.edu.iff.telerin.ast.InicioPara;
import br.edu.iff.telerin.ast.InicioSerial;
import br.edu.iff.telerin.ast.Interrupcao;
import br.edu.iff.telerin.ast.ItemBloco;
import br.edu.iff.telerin.ast.Nome;
import br.edu.iff.telerin.ast.Para;
import br.edu.iff.telerin.ast.Retorno;
import br.edu.iff.telerin.ast.Selecao;
import br.edu.iff.telerin.semantica.constantes.ValorConstante;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import java.math.BigInteger;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

// Traduz o corpo de uma rotina. As instruções vão para o fim de 'saida', na ordem de execução.
final class TradutorComandos {

    private static final TipoInteiro VOLTAS = new TipoInteiro(false, 32);

    private final Ambiente ambiente;
    private final TradutorExpressoes expressoes;
    // números dos laços abertos: o do topo é o alvo de lanca e vola_minya
    private final Deque<Integer> lacos = new ArrayDeque<>();
    private int numerados;

    private TradutorComandos(Ambiente ambiente) {
        this.ambiente = ambiente;
        this.expressoes = new TradutorExpressoes(ambiente);
    }

    static List<Instrucao> rotina(Bloco corpo, Ambiente ambiente) {
        return new TradutorComandos(ambiente).bloco(corpo);
    }

    private List<Instrucao> bloco(Bloco bloco) {
        List<Instrucao> saida = new ArrayList<>();
        bloco.itens().forEach(item -> this.item(item, saida));
        return saida;
    }

    private void item(ItemBloco item, List<Instrucao> saida) {
        switch (item) {
            case Constante constante -> this.constante(constante, saida);
            case br.edu.iff.telerin.ast.Variavel variavel -> this.variavel(variavel, saida);
            case Atribuicao atribuicao -> this.atribuicao(atribuicao, saida);
            case ComandoChamada comando ->
                    saida.add(new Instrucao.Executa(this.expressoes.chamada(comando.chamada(), saida)));
            case Condicional condicional -> this.condicional(condicional, saida);
            case Selecao selecao -> this.casos(selecao, 0, this.expressoes.avaliar(selecao.seletor(), saida), saida);
            case Enquanto enquanto -> this.enquanto(enquanto, saida);
            case Para para -> this.para(para, saida);
            case Faca faca -> this.faca(faca, saida);
            case Contado contado -> this.contado(contado, saida);
            case Interrupcao interrupcao -> saida.add(new Instrucao.Interrompe(this.lacos.element()));
            case Continuacao continuacao -> saida.add(new Instrucao.Continua(this.lacos.element()));
            case Retorno retorno -> saida.add(new Instrucao.Retorna(
                    retorno.valor().map(valor -> this.expressoes.avaliar(valor, saida))));
            case InicioSerial inicio -> saida.add(new Instrucao.IniciaSerial(inicio.taxa().valor().intValueExact()));
            case Impressao impressao -> this.impressao(impressao, saida);
            case EscritaRecurso escrita -> this.escrita(escrita, saida);
            case Espera espera -> saida.add(new Instrucao.Espera(this.expressoes.avaliar(espera.duracao(), saida)));
        }
    }

    // Constante de texto não é declarada: o valor já entrou no lugar de cada uso.
    private void constante(Constante constante, List<Instrucao> saida) {
        Variavel variavel = this.ambiente.declarar(constante, Variavel.Especie.CONSTANTE);
        if (variavel.tipo() != Basico.TEXTO) {
            saida.add(new Instrucao.Declara(variavel, this.expressoes.avaliar(constante.valor(), saida)));
        }
    }

    // O nome só existe depois do inicializador (22.2), que por isso é avaliado antes de declarar.
    private void variavel(br.edu.iff.telerin.ast.Variavel variavel, List<Instrucao> saida) {
        Expressao inicial = variavel.inicializador().orElseThrow(() ->
                new IllegalStateException("Variável local sem valor em " + variavel.posicao()));
        Valor valor = this.expressoes.avaliar(inicial, saida);
        saida.add(new Instrucao.Declara(this.ambiente.declarar(variavel, Variavel.Especie.LOCAL), valor));
    }

    // Em vetor[índice] = valor: índice, conferência, valor e só então a escrita (22.1).
    private void atribuicao(Atribuicao atribuicao, List<Instrucao> saida) {
        switch (atribuicao.alvo()) {
            case Nome nome -> saida.add(new Instrucao.Atribui(this.ambiente.variavel(nome),
                    this.expressoes.avaliar(atribuicao.valor(), saida)));
            case AcessoVetor acesso -> {
                Valor indice = this.expressoes.indice(acesso, saida);
                Valor valor = this.expressoes.avaliar(atribuicao.valor(), saida);
                saida.add(new Instrucao.AtribuiElemento(this.ambiente.variavel(acesso.vetor()), indice, valor));
            }
        }
    }

    private void impressao(Impressao impressao, List<Instrucao> saida) {
        Valor valor = this.expressoes.avaliar(impressao.valor(), saida);
        saida.add(switch (impressao.modo()) {
            case IMPRIME -> new Instrucao.Imprime(valor, false);
            case IMPRIME_LINHA -> new Instrucao.Imprime(valor, true);
            case ESCREVE_BYTE -> new Instrucao.EscreveByte(valor);
        });
    }

    private void escrita(EscritaRecurso escrita, List<Instrucao> saida) {
        Valor valor = this.expressoes.avaliar(escrita.valor(), saida);
        Variavel recurso = this.ambiente.variavel(escrita.recurso());
        saida.add(switch (escrita.modo()) {
            case DIGITAL -> new Instrucao.EscreveDigital(recurso, valor);
            case PWM -> new Instrucao.EscrevePwm(recurso, valor);
        });
    }

    // ---- decisões ----

    private void condicional(Condicional condicional, List<Instrucao> saida) {
        Valor valor = this.expressoes.avaliar(condicional.condicao(), saida);
        Valor condicao = valor;
        List<Instrucao> entao = new ArrayList<>();
        if (condicional.vinculo().isPresent()) {
            condicao = this.expressoes.calcular(Basico.LOGICO, new Operacao.Presenca(valor), saida);
            entao.add(new Instrucao.Calcula(
                    this.ambiente.declarar(condicional.vinculo().get(), Variavel.Especie.CONSTANTE),
                    new Operacao.Conteudo(valor)));
        }
        entao.addAll(this.bloco(condicional.entao()));
        saida.add(new Instrucao.Decisao(condicao, entao,
                condicional.senao().map(this::bloco).orElse(List.of())));
    }

    // Cada caso é testado no 'senão' do anterior: nenhum cai no seguinte, e lanca dentro de um caso
    // continua valendo para o laço de fora.
    private void casos(Selecao selecao, int numero, Valor seletor, List<Instrucao> saida) {
        if (numero == selecao.casos().size()) {
            selecao.padrao().ifPresent(padrao -> saida.addAll(this.bloco(padrao)));
            return;
        }
        Caso caso = selecao.casos().get(numero);
        Variavel igual = this.expressoes.calcular(Basico.LOGICO, new Operacao.Comparacao(Binaria.Operador.IGUAL,
                seletor, this.expressoes.avaliar(caso.valor(), saida)), saida);
        List<Instrucao> corpo = this.bloco(caso.corpo());
        List<Instrucao> senao = new ArrayList<>();
        this.casos(selecao, numero + 1, seletor, senao);
        saida.add(new Instrucao.Decisao(igual, corpo, senao));
    }

    // ---- laços ----

    private int abrirLaco() {
        this.numerados++;
        this.lacos.push(this.numerados);
        return this.numerados;
    }

    private List<Instrucao> corpoDoLaco(Bloco corpo) {
        List<Instrucao> saida = this.bloco(corpo);
        this.lacos.pop();
        return saida;
    }

    private List<Instrucao> teste(Expressao condicao, int laco) {
        List<Instrucao> saida = new ArrayList<>();
        saida.add(new Instrucao.SaiSeNao(this.expressoes.avaliar(condicao, saida), laco));
        return saida;
    }

    private void enquanto(Enquanto enquanto, List<Instrucao> saida) {
        int laco = this.abrirLaco();
        List<Instrucao> antes = this.teste(enquanto.condicao(), laco);
        saida.add(new Instrucao.Laco(laco, antes, this.corpoDoLaco(enquanto.corpo()), List.of()));
    }

    // O escopo abrange teste, atualização e corpo (22.6).
    private void para(Para para, List<Instrucao> saida) {
        List<Instrucao> escopo = new ArrayList<>();
        para.inicio().ifPresent(inicio -> this.inicio(inicio, escopo));
        int laco = this.abrirLaco();
        List<Instrucao> antes = para.condicao().map(condicao -> this.teste(condicao, laco)).orElse(List.of());
        List<Instrucao> corpo = this.corpoDoLaco(para.corpo());
        List<Instrucao> depois = new ArrayList<>();
        para.atualizacao().ifPresent(atualizacao -> this.item(atualizacao, depois));
        escopo.add(new Instrucao.Laco(laco, antes, corpo, depois));
        saida.add(new Instrucao.Escopo(escopo));
    }

    private void inicio(InicioPara inicio, List<Instrucao> saida) {
        switch (inicio) {
            case br.edu.iff.telerin.ast.Variavel variavel -> this.variavel(variavel, saida);
            case ComandoSimples comando -> this.item(comando, saida);
        }
    }

    private void faca(Faca faca, List<Instrucao> saida) {
        int laco = this.abrirLaco();
        List<Instrucao> corpo = this.corpoDoLaco(faca.corpo());
        saida.add(new Instrucao.Laco(laco, List.of(), corpo, this.teste(faca.condicao(), laco)));
    }

    // Conta para trás a partir da quantidade, avaliada uma vez: o contador cabe em 32 bits sem sinal
    // qualquer que seja o tipo da contagem, e não passa de zero.
    private void contado(Contado contado, List<Instrucao> saida) {
        Valor contagem = this.expressoes.avaliar(contado.contagem(), saida);
        Variavel restam = this.expressoes.calcular(VOLTAS, new Operacao.Contagem(contagem,
                Falha.em(contado.contagem().posicao(), CodigoErro.R_COUNT)), saida);
        int laco = this.abrirLaco();
        List<Instrucao> antes = new ArrayList<>();
        antes.add(new Instrucao.SaiSeNao(this.expressoes.calcular(Basico.LOGICO,
                new Operacao.Comparacao(Binaria.Operador.DIFERENTE, restam, voltas(0)), antes), laco));
        List<Instrucao> corpo = this.corpoDoLaco(contado.corpo());
        List<Instrucao> depois = new ArrayList<>();
        depois.add(new Instrucao.Atribui(restam, this.expressoes.calcular(VOLTAS,
                new Operacao.Aritmetica(Binaria.Operador.SUBTRACAO, restam, voltas(1), Optional.empty()), depois)));
        saida.add(new Instrucao.Laco(laco, antes, corpo, depois));
    }

    private static Imediato voltas(int quantidade) {
        return new Imediato(new ValorConstante.Inteiro(BigInteger.valueOf(quantidade), VOLTAS), VOLTAS);
    }
}
