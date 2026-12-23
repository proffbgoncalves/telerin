package br.edu.iff.telerin.semantica.tipos;

import static java.util.Objects.requireNonNull;

import br.edu.iff.telerin.ast.*;
import br.edu.iff.telerin.semantica.constantes.NumeroEmMensagem;
import br.edu.iff.telerin.semantica.constantes.ValorConstante;
import br.edu.iff.telerin.semantica.nomes.ResultadoNomes;
import br.edu.iff.telerin.semantica.simbolo.Simbolo;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import br.edu.iff.telerin.semantica.tipos.VerificadorTipos.Sessao;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

// Segunda metade da passada de tipos: percorre os corpos e confere se o tipo de cada expressão
// serve no lugar em que ela está. Quem diz qual é o tipo é a Sessao; os problemas ficam nela.
//
// Roda depois de verificarGlobais e ANTES da passada de recursos: é aqui que as constantes locais
// ganham valor, e os comandos de hardware podem usá-las. O valor de Impressao, EscritaRecurso e
// Espera é daquela passada e não é tipado aqui (o primeiro contexto vence).
public final class VerificadorComandos {

    private final ResultadoNomes nomes;
    private final Sessao sessao;

    private VerificadorComandos(ResultadoNomes nomes, Sessao sessao) {
        this.nomes = nomes;
        this.sessao = sessao;
    }

    public static void verificar(Programa programa, ResultadoNomes nomes, Sessao sessao) {
        requireNonNull(programa, "programa");
        requireNonNull(nomes, "nomes");
        requireNonNull(sessao, "sessao");
        VerificadorComandos verificador = new VerificadorComandos(nomes, sessao);
        for (Funcao funcao : programa.funcoes()) {
            verificador.bloco(funcao.corpo(), Rotina.de(verificador.simbolo(funcao)));
        }
        verificador.bloco(programa.minya(), Rotina.bloco("minya"));
        verificador.bloco(programa.vola(), Rotina.bloco("vola"));
    }

    // Onde o comando está, para conferir o auta. minya, vola e procedimento não devolvem valor.
    private record Rotina(String descricao, Optional<TipoSemantico> retorno) {

        static Rotina de(Simbolo funcao) {
            return funcao.categoria() == Simbolo.Categoria.PROCEDIMENTO
                    ? new Rotina("Procedimento " + funcao.nome(), Optional.empty())
                    : new Rotina("Função " + funcao.nome(), Optional.of(funcao.tipo()));
        }

        static Rotina bloco(String palavra) {
            return new Rotina("Bloco " + palavra, Optional.empty());
        }
    }

    // ---- comandos ----

    private void bloco(Bloco bloco, Rotina rotina) {
        bloco.itens().forEach(item -> this.item(item, rotina));
    }

    private void item(ItemBloco item, Rotina rotina) {
        switch (item) {
            case Constante constante -> this.sessao.verificarConstante(constante);
            case Variavel variavel -> this.variavel(variavel);
            case Atribuicao atribuicao -> this.atribuicao(atribuicao);
            case ComandoChamada comando -> this.sessao.chamadaComoComando(comando.chamada());
            case Condicional condicional -> this.condicional(condicional, rotina);
            case Selecao selecao -> this.selecao(selecao, rotina);
            case Enquanto enquanto -> {
                this.condicao(enquanto.condicao());
                this.bloco(enquanto.corpo(), rotina);
            }
            case Para para -> this.para(para, rotina);
            case Faca faca -> {
                this.bloco(faca.corpo(), rotina);
                this.condicao(faca.condicao());
            }
            case Contado contado -> {
                this.contagem(contado.contagem());
                this.bloco(contado.corpo(), rotina);
            }
            case Retorno retorno -> this.retorno(retorno, rotina);
            // valores destes três: passada de recursos (RegrasDeValores)
            case Impressao impressao -> { }
            case EscritaRecurso escrita -> { }
            case Espera espera -> { }
            case InicioSerial inicio -> { }
            // laço de lanca e vola_minya: passada de fluxo
            case Interrupcao interrupcao -> { }
            case Continuacao continuacao -> { }
        }
    }

    private void variavel(Variavel variavel) {
        TipoSemantico tipo = this.simbolo(variavel).tipo();
        variavel.inicializador().ifPresent(valor -> this.sessao.exigir(valor, tipo));
    }

    // Quem decide se o alvo é gravável é a raiz: elemento de constante também não muda (22.2).
    private void atribuicao(Atribuicao atribuicao) {
        Nome raiz = switch (atribuicao.alvo()) {
            case Nome nome -> nome;
            case AcessoVetor acesso -> acesso.vetor();
        };
        Simbolo simbolo = this.simbolo(raiz);
        if (!simbolo.gravavel()) {
            this.sessao.reportar(raiz, "Não é gravável: " + raiz.texto());
            if (atribuicao.alvo() instanceof AcessoVetor acesso) {
                this.semDestino(acesso.indice());
            }
            this.semDestino(atribuicao.valor());
            return;
        }
        this.conferir(atribuicao.valor(), this.sessao.tipoDe(atribuicao.alvo()));
    }

    // né_cava opcional han nome: a condição é o opcional; sem han, é um valor lógico (22.4).
    private void condicional(Condicional condicional, Rotina rotina) {
        if (condicional.vinculo().isPresent()) {
            TipoSemantico tipo = this.sessao.tipoDe(condicional.condicao());
            if (!tipo.erro() && tipo != Basico.OPCIONAL) {
                this.sessao.reportar(condicional.condicao(), "Condição com han deve ser mapa_min: " + tipo);
            }
        } else {
            this.condicao(condicional.condicao());
        }
        this.bloco(condicional.entao(), rotina);
        condicional.senao().ifPresent(bloco -> this.bloco(bloco, rotina));
    }

    private void para(Para para, Rotina rotina) {
        para.inicio().ifPresent(inicio -> {
            switch (inicio) {
                case Variavel variavel -> this.variavel(variavel);
                case ComandoSimples comando -> this.item(comando, rotina);
            }
        });
        para.condicao().ifPresent(this::condicao);
        para.atualizacao().ifPresent(comando -> this.item(comando, rotina));
        this.bloco(para.corpo(), rotina);
    }

    private void condicao(Expressao condicao) {
        TipoSemantico tipo = this.sessao.tipoDe(condicao);
        if (!tipo.erro() && tipo != Basico.LOGICO) {
            this.sessao.reportar(condicao, "Condição deve ser né_lambë: " + tipo);
        }
    }

    // Contagem negativa conhecida é rejeitada aqui; a que depende da execução falha com R-COUNT.
    private void contagem(Expressao contagem) {
        TipoSemantico tipo = this.sessao.tipoDe(contagem);
        if (!tipo.erro() && !(tipo instanceof TipoInteiro)) {
            this.sessao.reportar(contagem, "Contagem de vola_canat deve ser inteira: " + tipo);
        }
        this.sessao.constanteInteira(contagem).filter(valor -> valor.signum() < 0).ifPresent(valor ->
                this.sessao.reportar(contagem, "Contagem de vola_canat negativa: " + NumeroEmMensagem.de(valor)));
    }

    private void retorno(Retorno retorno, Rotina rotina) {
        if (rotina.retorno().isEmpty()) {
            retorno.valor().ifPresent(valor -> {
                this.sessao.reportar(retorno, rotina.descricao() + " não devolve valor: use auta;");
                this.semDestino(valor);
            });
        } else if (retorno.valor().isEmpty()) {
            this.sessao.reportar(retorno, rotina.descricao() + " deve devolver " + rotina.retorno().get());
        } else {
            this.sessao.exigir(retorno.valor().get(), rotina.retorno().get());
        }
    }

    // ---- seleção ----

    // Os casos são comparados pelo valor já calculado: 1 e 0 + 1 são o mesmo caso (22.6).
    private void selecao(Selecao selecao, Rotina rotina) {
        TipoSemantico tipo = this.sessao.tipoDe(selecao.seletor());
        if (!tipo.erro() && !selecionavel(tipo)) {
            this.sessao.reportar(selecao.seletor(),
                    "Seletor de car_heco deve ser inteiro, né_lambë ou duimë_dammë: " + tipo);
            tipo = Basico.ERRO;
        }
        Set<ValorConstante> vistos = new HashSet<>();
        for (Caso caso : selecao.casos()) {
            this.caso(caso, tipo, vistos);
            this.bloco(caso.corpo(), rotina);
        }
        selecao.padrao().ifPresent(bloco -> this.bloco(bloco, rotina));
    }

    private static boolean selecionavel(TipoSemantico tipo) {
        return tipo instanceof TipoInteiro || tipo == Basico.LOGICO || tipo == Basico.NIVEL;
    }

    private void caso(Caso caso, TipoSemantico seletor, Set<ValorConstante> vistos) {
        if (this.conferir(caso.valor(), seletor).erro()) {
            return;
        }
        Optional<ValorConstante> valor = this.sessao.valorConstante(caso.valor());
        if (valor.isEmpty()) {
            this.sessao.reportar(caso.valor(), "Valor de car_min deve ser constante");
        } else if (!vistos.add(valor.get())) {
            this.sessao.reportar(caso.valor(), "Caso duplicado: " + descrever(valor.get()));
        }
    }

    private static String descrever(ValorConstante valor) {
        return switch (valor) {
            case ValorConstante.Inteiro inteiro -> NumeroEmMensagem.de(inteiro.valor());
            case ValorConstante.Logico logico -> logico.valor() ? "né" : "aba_né";
            case ValorConstante.Nivel nivel -> nivel.alto() ? "duimë" : "dammë";
            case ValorConstante.Real real -> throw naoSelecionavel(real);
            case ValorConstante.Duracao duracao -> throw naoSelecionavel(duracao);
            case ValorConstante.Texto texto -> throw naoSelecionavel(texto);
            case ValorConstante.Vetor vetor -> throw naoSelecionavel(vetor);
        };
    }

    private static IllegalStateException naoSelecionavel(ValorConstante valor) {
        return new IllegalStateException("Caso de tipo não selecionável: " + valor);
    }

    // ---- apoio ----

    // Destino que já deu erro não cobra tipo, mas os erros de dentro da expressão ainda aparecem.
    private TipoSemantico conferir(Expressao valor, TipoSemantico esperado) {
        if (esperado.erro()) {
            this.semDestino(valor);
            return Basico.ERRO;
        }
        return this.sessao.exigir(valor, esperado);
    }

    // Lista só tem tipo com destino; sem ele, tipa os elementos para não gerar erro em cascata.
    private void semDestino(Expressao valor) {
        if (valor instanceof ListaVetor lista) {
            lista.elementos().forEach(this::semDestino);
        } else {
            this.sessao.tipoDe(valor);
        }
    }

    private Simbolo simbolo(No no) {
        return this.nomes.simboloDe(no).orElseThrow(() ->
                new IllegalStateException("Sem vínculo para o nó em " + no.posicao() + ": " + no));
    }
}
