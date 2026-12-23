package br.edu.iff.telerin.semantica.recursos;

import static java.util.Objects.requireNonNull;

import br.edu.iff.telerin.ast.Bloco;
import br.edu.iff.telerin.ast.Chamada;
import br.edu.iff.telerin.ast.EscritaRecurso;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.ast.Leitura;
import br.edu.iff.telerin.ast.No;
import br.edu.iff.telerin.ast.Nome;
import br.edu.iff.telerin.semantica.nomes.ResultadoNomes;
import br.edu.iff.telerin.semantica.simbolo.Simbolo;
import br.edu.iff.telerin.semantica.tipo.Capacidade;
import br.edu.iff.telerin.semantica.tipo.TipoRecurso;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

// O que cada operação exige do recurso (seção 22.5) e a capacidade dos argumentos de recurso.
// O recurso de uma operação é o que o vínculo do nome aponta: recurso de hauda ou parâmetro de
// capacidade. Nome sem vínculo ou de outra categoria é assunto da passada de nomes, não daqui.
// O tipo do valor escrito e o que 'pet' aceita são de RegrasDeValores, no mesmo pacote.
final class RegrasDeCapacidade {

    private static final List<Capacidade> LEITURA_DIGITAL =
            List.of(Capacidade.ENTRADA_DIGITAL, Capacidade.ENTRADA_PULLUP);

    private final ResultadoNomes nomes;
    private final Relator relator;

    RegrasDeCapacidade(ResultadoNomes nomes, Relator relator) {
        this.nomes = requireNonNull(nomes, "nomes");
        this.relator = requireNonNull(relator, "relator");
    }

    void verificar(List<Bloco> corpos) {
        corpos.forEach(corpo -> Percurso.nos(corpo).forEach(this::verificarNo));
    }

    private void verificarNo(No no) {
        if (no instanceof EscritaRecurso escrita) {
            this.verificarEscrita(escrita);
        } else if (no instanceof Leitura leitura) {
            leitura.recurso().ifPresent(recurso -> this.verificarLeitura(leitura, recurso));
        } else if (no instanceof Chamada chamada) {
            this.verificarArgumentos(chamada);
        }
    }

    // ---- escrita e leitura ----

    private void verificarEscrita(EscritaRecurso escrita) {
        Capacidade exigida = escrita.modo() == EscritaRecurso.Modo.DIGITAL
                ? Capacidade.SAIDA_DIGITAL
                : Capacidade.SAIDA_PWM;
        this.exigir(escrita.recurso(), List.of(exigida), escrita.modo().palavra());
    }

    private void verificarLeitura(Leitura leitura, Nome recurso) {
        List<Capacidade> aceitas = leitura.tipo() == Leitura.Tipo.DIGITAL
                ? LEITURA_DIGITAL
                : List.of(Capacidade.ENTRADA_ANALOGICA);
        this.exigir(recurso, aceitas, leitura.tipo().palavra());
    }

    private void exigir(Nome nome, List<Capacidade> aceitas, String operacao) {
        this.recursoDe(nome).ifPresent(tipo -> {
            if (!aceitas.contains(tipo.capacidade())) {
                String esperado = aceitas.stream().map(Capacidade::palavra).collect(Collectors.joining(" ou "));
                this.relator.reportar(nome, "Recurso inadequado para " + operacao + ": " + nome.texto()
                        + " é " + tipo + ", exige " + esperado);
            }
        });
    }

    // ---- argumentos de recurso ----

    private void verificarArgumentos(Chamada chamada) {
        this.nomes.simboloDe(chamada.funcao()).filter(Simbolo::chamavel).ifPresent(funcao -> {
            List<Simbolo> parametros = funcao.parametros();
            List<Expressao> argumentos = chamada.argumentos();
            int pares = Math.min(parametros.size(), argumentos.size());
            for (int i = 0; i < pares; i++) {
                if (parametros.get(i).tipo() instanceof TipoRecurso esperado) {
                    this.verificarArgumento(parametros.get(i), esperado, argumentos.get(i));
                }
            }
        });
    }

    // O argumento é só o nome de um recurso (ou parâmetro de capacidade) de capacidade idêntica.
    private void verificarArgumento(Simbolo parametro, TipoRecurso esperado, Expressao argumento) {
        String exigencia = "Argumento do parâmetro " + parametro.nome() + " deve ser o nome de um recurso " + esperado;
        if (!(argumento instanceof Nome nome)) {
            this.relator.reportar(argumento, exigencia);
            return;
        }
        Optional<Simbolo> simbolo = this.nomes.simboloDe(nome);
        if (simbolo.isEmpty()) {
            return;
        }
        if (!(simbolo.get().recurso() && simbolo.get().tipo() instanceof TipoRecurso recebido)) {
            this.relator.reportar(nome, exigencia);
        } else if (recebido.capacidade() != esperado.capacidade()) {
            this.relator.reportar(nome, "Parâmetro " + parametro.nome() + " exige " + esperado
                    + ", mas " + nome.texto() + " é " + recebido);
        }
    }

    private Optional<TipoRecurso> recursoDe(Nome nome) {
        return this.nomes.simboloDe(nome)
                .filter(Simbolo::recurso)
                .map(Simbolo::tipo)
                .filter(TipoRecurso.class::isInstance)
                .map(TipoRecurso.class::cast);
    }
}
