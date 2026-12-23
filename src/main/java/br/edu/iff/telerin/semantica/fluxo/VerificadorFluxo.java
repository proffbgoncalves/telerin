package br.edu.iff.telerin.semantica.fluxo;

import static java.util.Objects.requireNonNull;

import br.edu.iff.telerin.ast.*;
import br.edu.iff.telerin.semantica.Diagnostico;
import br.edu.iff.telerin.semantica.nomes.ResultadoNomes;
import br.edu.iff.telerin.semantica.simbolo.Simbolo;
import java.util.ArrayList;
import java.util.List;

// Regras de fluxo da seção 22.6: lanca e vola_minya só dentro de laço, função com resultado
// retorna em todos os caminhos e recursão proibida. Verifica todos os corpos, inclusive os de
// funções nunca chamadas. Exige os vínculos da passada de nomes.
public final class VerificadorFluxo {

    private final ResultadoNomes nomes;
    private final List<Diagnostico> problemas = new ArrayList<>();

    private VerificadorFluxo(ResultadoNomes nomes) {
        this.nomes = nomes;
    }

    public static List<Diagnostico> verificar(Programa programa, ResultadoNomes nomes) {
        requireNonNull(programa, "programa");
        requireNonNull(nomes, "nomes");
        VerificadorFluxo verificador = new VerificadorFluxo(nomes);
        programa.funcoes().forEach(verificador::funcao);
        verificador.bloco(programa.minya(), false);
        verificador.bloco(programa.vola(), false); // vola se repete, mas não é um laço explícito
        verificador.problemas.addAll(GrafoDeChamadas.recursoes(programa, nomes));
        return verificador.problemas.stream().sorted().toList();
    }

    // O contexto de laço não atravessa função: cada corpo começa fora de laço.
    private void funcao(Funcao funcao) {
        this.bloco(funcao.corpo(), false);
        boolean devolveValor = this.nomes.simboloDe(funcao)
                .map(simbolo -> simbolo.categoria() == Simbolo.Categoria.FUNCAO)
                .orElseThrow(() -> new IllegalStateException("Função sem vínculo: " + funcao.nome().texto()));
        if (devolveValor && !retorna(funcao.corpo())) {
            this.reportar(funcao.nome(), "Nem todos os caminhos retornam: " + funcao.nome().texto());
        }
    }

    // ---- lanca e vola_minya ----

    private void bloco(Bloco bloco, boolean emLaco) {
        bloco.itens().forEach(item -> this.item(item, emLaco));
    }

    private void item(ItemBloco item, boolean emLaco) {
        switch (item) {
            case Interrupcao interrupcao -> this.exigirLaco(interrupcao, "lanca", emLaco);
            case Continuacao continuacao -> this.exigirLaco(continuacao, "vola_minya", emLaco);
            case Enquanto enquanto -> this.bloco(enquanto.corpo(), true);
            case Para para -> this.bloco(para.corpo(), true);
            case Faca faca -> this.bloco(faca.corpo(), true);
            case Contado contado -> this.bloco(contado.corpo(), true);
            case Condicional condicional -> {
                this.bloco(condicional.entao(), emLaco);
                condicional.senao().ifPresent(senao -> this.bloco(senao, emLaco));
            }
            // a seleção não é laço: o lanca dentro dela é do laço de fora, se houver
            case Selecao selecao -> {
                selecao.casos().forEach(caso -> this.bloco(caso.corpo(), emLaco));
                selecao.padrao().ifPresent(padrao -> this.bloco(padrao, emLaco));
            }
            case Declaracao declaracao -> { }
            case Atribuicao atribuicao -> { }
            case Acao acao -> { }
            case InicioSerial inicio -> { }
            case Retorno retorno -> { }
        }
    }

    private void exigirLaco(No comando, String palavra, boolean emLaco) {
        if (!emLaco) {
            this.reportar(comando, palavra + " fora de laço");
        }
    }

    // ---- retorno em todos os caminhos ----

    // Basta um item que sempre retorna: o que vier depois dele não é alcançado.
    private static boolean retorna(Bloco bloco) {
        return bloco.itens().stream().anyMatch(VerificadorFluxo::retorna);
    }

    // Verificação conservadora: nenhum laço garante retorno, nem 'vola_né né'.
    private static boolean retorna(ItemBloco item) {
        return switch (item) {
            case Retorno retorno -> true;
            case Condicional condicional -> retorna(condicional.entao())
                    && condicional.senao().map(VerificadorFluxo::retorna).orElse(false);
            case Selecao selecao -> selecao.casos().stream().allMatch(caso -> retorna(caso.corpo()))
                    && selecao.padrao().map(VerificadorFluxo::retorna).orElse(false);
            case Enquanto enquanto -> false;
            case Para para -> false;
            case Faca faca -> false;
            case Contado contado -> false;
            case Declaracao declaracao -> false;
            case Atribuicao atribuicao -> false;
            case Acao acao -> false;
            case InicioSerial inicio -> false;
            case Interrupcao interrupcao -> false;
            case Continuacao continuacao -> false;
        };
    }

    private void reportar(No no, String mensagem) {
        this.problemas.add(new Diagnostico(no.posicao(), mensagem));
    }
}
