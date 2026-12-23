package br.edu.iff.telerin.geracao;

import br.edu.iff.telerin.ast.Pino;
import br.edu.iff.telerin.ri.Imediato;
import br.edu.iff.telerin.ri.Instrucao;
import br.edu.iff.telerin.ri.ProgramaRi;
import br.edu.iff.telerin.ri.Valor;
import br.edu.iff.telerin.ri.Variavel;
import br.edu.iff.telerin.semantica.tipo.Capacidade;
import br.edu.iff.telerin.semantica.tipo.TipoRecurso;
import java.util.List;
import java.util.stream.Collectors;

// Escreve o .ino a partir da representação: recursos, globais, funções, setup (minya) e loop (vola).
public final class GeradorCpp {

    private final ProgramaRi programa;
    private final Nomes nomes;
    private final Escritor saida = new Escritor();

    private GeradorCpp(ProgramaRi programa) {
        this.programa = programa;
        this.nomes = new Nomes(programa);
    }

    public static String gerar(ProgramaRi programa) {
        return new GeradorCpp(programa).gerar();
    }

    private String gerar() {
        this.saida.linha("// Gerado pelo compilador Telerin. Alterações aqui se perdem na próxima compilação.");
        if (this.programa.minya().stream().anyMatch(Instrucao.IniciaSerial.class::isInstance)) {
            this.saida.linha("#define TEL_USA_SERIAL");
        }
        this.saida.linha("#include \"telerin_rt.h\"");
        this.recursos();
        this.globais();
        this.prototipos();
        this.desligarSaidas();
        for (ProgramaRi.Funcao funcao : this.programa.funcoes()) {
            this.saida.linha("");
            this.rotina(this.assinatura(funcao), List.of(), funcao.corpo());
        }
        this.saida.linha("");
        this.rotina("void setup()", this.programa.recursos(), this.programa.minya());
        this.saida.linha("");
        this.rotina("void loop()", List.of(), this.programa.vola());
        return this.saida.texto();
    }

    // Um recurso é o número do pino; os analógicos contam a partir de A0.
    private void recursos() {
        this.separar(!this.programa.recursos().isEmpty());
        for (ProgramaRi.Recurso recurso : this.programa.recursos()) {
            this.saida.linha("const uint8_t %s = %s;", this.nomes.de(recurso.variavel()),
                    recurso.pino() == Pino.Tipo.ANALOGICO ? "A0 + " + recurso.numero() : recurso.numero());
        }
    }

    private void globais() {
        this.separar(!this.programa.globais().isEmpty());
        for (ProgramaRi.Global global : this.programa.globais()) {
            Variavel variavel = global.variavel();
            // só o instante nasce sem valor: a semântica garante que minya o atribui antes do uso
            this.saida.linha("%s%s %s = %s;", variavel.especie() == Variavel.Especie.CONSTANTE ? "const " : "",
                    TiposCpp.tipo(variavel.tipo()), this.nomes.de(variavel),
                    global.valor().map(GeradorCpp::constante).orElse("0"));
        }
    }

    // Em Telerin a ordem das funções não importa; em C++, o protótipo precisa vir antes do uso.
    private void prototipos() {
        this.separar(!this.programa.funcoes().isEmpty());
        this.programa.funcoes().forEach(funcao -> this.saida.linha(this.assinatura(funcao) + ";"));
    }

    private String assinatura(ProgramaRi.Funcao funcao) {
        return TiposCpp.tipo(funcao.retorno()) + " " + this.nomes.de(funcao.nome()) + funcao.parametros().stream()
                .map(parametro -> TiposCpp.tipo(parametro.tipo()) + " " + this.nomes.de(parametro))
                .collect(Collectors.joining(", ", "(", ")"));
    }

    // Chamada por tel_falha antes de parar o programa (22.7).
    private void desligarSaidas() {
        this.saida.linha("");
        this.saida.abrir("void tel_desligar_saidas()");
        for (ProgramaRi.Recurso recurso : this.programa.recursos()) {
            switch (capacidade(recurso)) {
                case SAIDA_DIGITAL -> this.saida.linha("digitalWrite(%s, LOW);", this.nomes.de(recurso.variavel()));
                case SAIDA_PWM -> this.saida.linha("analogWrite(%s, 0);", this.nomes.de(recurso.variavel()));
                case ENTRADA_DIGITAL, ENTRADA_PULLUP, ENTRADA_ANALOGICA -> {
                    // entrada não tem o que desligar
                }
            }
        }
        this.saida.fechar();
    }

    private void rotina(String cabecalho, List<ProgramaRi.Recurso> configurar, List<Instrucao> corpo) {
        this.saida.abrir(cabecalho);
        configurar.forEach(this::configurar);
        if (!corpo.isEmpty()) {
            throw new UnsupportedOperationException("Instruções ainda não são geradas");
        }
        this.saida.fechar();
    }

    // O nível da saída é escolhido antes de o pino virar saída, para ele não passar pelo outro (22.5).
    private void configurar(ProgramaRi.Recurso recurso) {
        String pino = this.nomes.de(recurso.variavel());
        switch (capacidade(recurso)) {
            case SAIDA_DIGITAL -> {
                this.saida.linha("digitalWrite(%s, %s);", pino, inicial(recurso));
                this.saida.linha("pinMode(%s, OUTPUT);", pino);
            }
            case SAIDA_PWM -> {
                this.saida.linha("digitalWrite(%s, LOW);", pino);
                this.saida.linha("pinMode(%s, OUTPUT);", pino);
                this.saida.linha("analogWrite(%s, %s);", pino, inicial(recurso));
            }
            case ENTRADA_DIGITAL, ENTRADA_ANALOGICA -> this.saida.linha("pinMode(%s, INPUT);", pino);
            case ENTRADA_PULLUP -> this.saida.linha("pinMode(%s, INPUT_PULLUP);", pino);
        }
    }

    private static Capacidade capacidade(ProgramaRi.Recurso recurso) {
        return ((TipoRecurso) recurso.variavel().tipo()).capacidade();
    }

    private static String inicial(ProgramaRi.Recurso recurso) {
        return constante(recurso.inicial().orElseThrow(() ->
                new IllegalStateException("Saída sem valor inicial: " + recurso.variavel().nome())));
    }

    private static String constante(Valor valor) {
        return TiposCpp.inicializador((Imediato) valor);
    }

    private void separar(boolean temGrupo) {
        if (temGrupo) {
            this.saida.linha("");
        }
    }
}
