package br.edu.iff.telerin;

import static java.util.Objects.requireNonNull;

import java.io.PrintStream;
import java.util.Optional;
import org.antlr.v4.runtime.BaseErrorListener;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;
import org.antlr.v4.runtime.misc.ParseCancellationException;

// O caminho do texto à árvore do parser, usado pelo Main e pelos testes. Os erros saem em
// 'erros', no formato arquivo:linha:coluna. Com erro léxico, o parser não é executado.
public final class AnaliseSintatica {

    private final String nome;
    private final PrintStream erros;
    private final CommonTokenStream tokens;
    private final int errosLexicos;
    private final TelerinParser parser;

    public AnaliseSintatica(String fonte, String nome, PrintStream erros) {
        this.nome = requireNonNull(nome, "nome");
        this.erros = requireNonNull(erros, "erros");
        TelerinLexer lexer = new TelerinLexer(CharStreams.fromString(fonte, nome));
        ColetorErros coletor = new ColetorErros(nome, "léxico", erros);
        lexer.removeErrorListeners();
        lexer.addErrorListener(coletor);
        this.tokens = new CommonTokenStream(lexer);
        this.tokens.fill();
        this.errosLexicos = coletor.getTotal();
        this.parser = new TelerinParser(this.tokens);
    }

    public String nome() {
        return this.nome;
    }

    public CommonTokenStream tokens() {
        return this.tokens;
    }

    public int errosLexicos() {
        return this.errosLexicos;
    }

    public TelerinParser parser() {
        return this.parser;
    }

    // Vazio se houve erro léxico ou sintático (já impresso). Chame uma vez: consome os tokens.
    public Optional<TelerinParser.ProgramaContext> programa() {
        if (this.errosLexicos > 0) {
            this.erros.printf("%d erro(s) léxico(s) em %s%n", this.errosLexicos, this.nome);
            return Optional.empty();
        }
        ColetorErros coletor = new ColetorErros(this.nome, "sintático", this.erros);
        this.parser.removeErrorListeners();
        this.parser.addErrorListener(coletor);
        this.parser.addErrorListener(new PararNoPrimeiroErro());
        this.parser.setErrorHandler(new EstrategiaErros());
        try {
            TelerinParser.ProgramaContext arvore = this.parser.programa();
            if (coletor.getTotal() == 0) {
                return Optional.of(arvore);
            }
        } catch (ParseCancellationException e) {
            // o coletor já imprimiu o erro
        }
        this.erros.printf("erro sintático em %s; análise interrompida%n", this.nome);
        return Optional.empty();
    }

    // Para no primeiro erro sintático: os seguintes costumam ser efeito em cascata.
    private static final class PararNoPrimeiroErro extends BaseErrorListener {
        @Override
        public void syntaxError(Recognizer<?, ?> recognizer, Object simboloOfensor,
                int linha, int coluna, String mensagem, RecognitionException e) {
            throw new ParseCancellationException(mensagem, e);
        }
    }
}
