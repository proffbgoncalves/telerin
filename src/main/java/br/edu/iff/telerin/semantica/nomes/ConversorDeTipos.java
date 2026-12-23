package br.edu.iff.telerin.semantica.nomes;

import static java.util.Objects.requireNonNull;

import br.edu.iff.telerin.ast.Inteiro;
import br.edu.iff.telerin.ast.No;
import br.edu.iff.telerin.ast.TipoEscrito;
import br.edu.iff.telerin.ast.TipoSimples;
import br.edu.iff.telerin.ast.TipoVetor;
import br.edu.iff.telerin.semantica.Diagnostico;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.Capacidade;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipo.TipoRecurso;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import br.edu.iff.telerin.semantica.tipo.Vetor;
import java.math.BigInteger;
import java.util.function.Consumer;

// Transforma o tipo como foi escrito (TipoEscrito) no tipo com significado (TipoSemantico) e
// confere se esse tipo é permitido onde foi usado. Erro reportado devolve ERRO, que não gera
// novas mensagens adiante.
public final class ConversorDeTipos {

    // Onde o tipo aparece. Cada lugar admite um conjunto de tipos (seções 6, 20, 22.4 e 22.6).
    public enum Uso {
        VARIAVEL_GLOBAL("variável global"),
        VARIAVEL_LOCAL("variável"),
        CONSTANTE("constante"),
        PARAMETRO("parâmetro"),
        RETORNO("retorno"),
        ELEMENTO_DE_VETOR("elemento de vetor");

        private final String descricao;

        Uso(String descricao) {
            this.descricao = descricao;
        }
    }

    private final Consumer<Diagnostico> problemas;

    public ConversorDeTipos(Consumer<Diagnostico> problemas) {
        this.problemas = requireNonNull(problemas, "problemas");
    }

    public TipoSemantico converter(TipoEscrito escrito, Uso uso) {
        return switch (escrito) {
            case TipoSimples simples -> this.converterSimples(simples, uso);
            case TipoVetor vetor -> this.converterVetor(vetor, uso);
        };
    }

    // A capacidade que um tipo de recurso escrito declara.
    public static Capacidade capacidade(TipoSimples.Base base) {
        return switch (base) {
            case SAIDA_DIGITAL -> Capacidade.SAIDA_DIGITAL;
            case ENTRADA_DIGITAL -> Capacidade.ENTRADA_DIGITAL;
            case ENTRADA_PULLUP -> Capacidade.ENTRADA_PULLUP;
            case ENTRADA_ANALOGICA -> Capacidade.ENTRADA_ANALOGICA;
            case SAIDA_PWM -> Capacidade.SAIDA_PWM;
            case INTEIRO, BYTE, REAL, LOGICO, NIVEL, DURACAO, INSTANTE, TEXTO, OPCIONAL, VAZIO ->
                    throw new IllegalArgumentException("Não é tipo de recurso: " + base.palavra());
        };
    }

    private TipoSemantico converterSimples(TipoSimples simples, Uso uso) {
        TipoSemantico tipo = this.significado(simples);
        return this.admitir(tipo, simples, uso);
    }

    private TipoSemantico converterVetor(TipoVetor escrito, Uso uso) {
        TipoSemantico elemento = this.converterSimples(escrito.elemento(), Uso.ELEMENTO_DE_VETOR);
        boolean tamanhoValido = this.tamanhoValido(escrito.tamanho());
        if (elemento.erro() || !tamanhoValido) {
            return Basico.ERRO;
        }
        Vetor vetor = new Vetor(elemento, escrito.tamanho().valor().intValueExact());
        return this.admitir(vetor, escrito, uso);
    }

    // O que o tipo escrito quer dizer, sem olhar onde foi usado.
    private TipoSemantico significado(TipoSimples simples) {
        return switch (simples.base()) {
            case INTEIRO -> this.inteiro(simples, true, 32);
            case BYTE -> this.inteiro(simples, false, 8);
            case REAL -> Basico.REAL;
            case LOGICO -> Basico.LOGICO;
            case NIVEL -> Basico.NIVEL;
            case DURACAO -> Basico.DURACAO;
            case INSTANTE -> Basico.INSTANTE;
            case TEXTO -> Basico.TEXTO;
            case OPCIONAL -> Basico.OPCIONAL;
            case VAZIO -> Basico.VAZIO;
            case SAIDA_DIGITAL, ENTRADA_DIGITAL, ENTRADA_PULLUP, ENTRADA_ANALOGICA, SAIDA_PWM ->
                    new TipoRecurso(capacidade(simples.base()));
        };
    }

    private TipoSemantico inteiro(TipoSimples simples, boolean comSinal, int larguraPadrao) {
        if (simples.largura().isEmpty()) {
            return new TipoInteiro(comSinal, larguraPadrao);
        }
        Inteiro largura = simples.largura().get();
        BigInteger valor = largura.valor();
        if (valor.bitLength() > 31 || !TipoInteiro.larguraValida(valor.intValueExact())) {
            this.reportar(largura, "Largura inválida: " + valor);
            return Basico.ERRO;
        }
        return new TipoInteiro(comSinal, valor.intValueExact());
    }

    private boolean tamanhoValido(Inteiro tamanho) {
        BigInteger valor = tamanho.valor();
        boolean valido = valor.signum() > 0 && valor.compareTo(BigInteger.valueOf(Vetor.TAMANHO_MAXIMO)) <= 0;
        if (!valido) {
            this.reportar(tamanho, "Tamanho de vetor inválido: " + valor);
        }
        return valido;
    }

    private TipoSemantico admitir(TipoSemantico tipo, TipoEscrito escrito, Uso uso) {
        if (tipo.erro()) {
            return tipo;
        }
        if (!permitido(tipo, uso)) {
            this.reportar(escrito, "Tipo inválido para " + uso.descricao + ": " + tipo);
            return Basico.ERRO;
        }
        return tipo;
    }

    // Tipos que guardam dados: o que variáveis, parâmetros e retornos costumam admitir.
    private static boolean dado(TipoSemantico tipo) {
        return tipo instanceof TipoInteiro || tipo instanceof Vetor
                || tipo == Basico.REAL || tipo == Basico.LOGICO || tipo == Basico.NIVEL
                || tipo == Basico.DURACAO || tipo == Basico.INSTANTE || tipo == Basico.OPCIONAL;
    }

    private static boolean permitido(TipoSemantico tipo, Uso uso) {
        return switch (uso) {
            // Elementos: inteiros, duinë, lógicos e níveis (seção 22.6).
            case ELEMENTO_DE_VETOR -> tipo instanceof TipoInteiro
                    || tipo == Basico.REAL || tipo == Basico.LOGICO || tipo == Basico.NIVEL;
            case VARIAVEL_LOCAL -> dado(tipo);
            // O opcional não admite declaração global (seção 22.4).
            case VARIAVEL_GLOBAL -> dado(tipo) && tipo != Basico.OPCIONAL;
            // Texto só existe como constante; o opcional não tem inicializador constante.
            case CONSTANTE -> (dado(tipo) && tipo != Basico.OPCIONAL) || tipo == Basico.TEXTO;
            // Recursos entram como parâmetros de capacidade (seção 22.5).
            case PARAMETRO -> dado(tipo) || tipo instanceof TipoRecurso;
            // aba_car marca o procedimento; texto e recursos não são retornáveis (seção 22.6).
            case RETORNO -> dado(tipo) || tipo == Basico.VAZIO;
        };
    }

    private void reportar(No no, String mensagem) {
        this.problemas.accept(new Diagnostico(no.posicao(), mensagem));
    }
}
