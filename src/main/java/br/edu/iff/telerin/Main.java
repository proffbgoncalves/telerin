package br.edu.iff.telerin;

import br.edu.iff.telerin.ast.Programa;
import br.edu.iff.telerin.geracao.GeradorCpp;
import br.edu.iff.telerin.geracao.PastaDoSketch;
import br.edu.iff.telerin.ri.ImpressoraRi;
import br.edu.iff.telerin.ri.Tradutor;
import br.edu.iff.telerin.semantica.AnalisadorSemantico;
import br.edu.iff.telerin.semantica.ResultadoSemantico;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Optional;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.Token;

public final class Main {

    private static final String EXEMPLO = "/exemplo.tel";

    private enum Modo {
        COMPLETO(""),            // até a semântica; imprime a árvore do parser
        TOKENS("--tokens"),      // só o lexer
        SINTATICO("--sintatico"), // até o parser; imprime a árvore
        LISP("--lisp"),          // até o parser; árvore em uma linha
        AST("--ast"),            // até a construção da AST
        SIMBOLOS("--simbolos"),  // até a semântica; imprime a tabela de símbolos
        RI("--ri"),              // até a representação para geração de código; imprime as instruções
        GERAR("--saida");        // tudo; grava o .ino na pasta dada

        private final String opcao;

        Modo(String opcao) {
            this.opcao = opcao;
        }
    }

    private Main() {
    }

    public static void main(String[] args) {
        PrintStream saida = new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8);
        PrintStream erros = new PrintStream(new FileOutputStream(FileDescriptor.err), true, StandardCharsets.UTF_8);
        int codigo = executar(args, saida, erros);
        if (codigo != 0) {
            System.exit(codigo);
        }
    }

    // 0: sem erros; 1: erro de leitura ou do programa Telerin; 2: uso incorreto.
    static int executar(String[] args, PrintStream saida, PrintStream erros) {
        Modo modo = Modo.COMPLETO;
        String caminho = null;
        String saidaPedida = null;
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (arg.startsWith("--")) {
                Optional<Modo> pedido = modoDe(arg);
                if (pedido.isEmpty() || modo != Modo.COMPLETO) {
                    return uso(erros);
                }
                modo = pedido.get();
                if (modo == Modo.GERAR) {
                    i++;
                    if (i == args.length || args[i].isEmpty() || args[i].startsWith("--")) {
                        return uso(erros);
                    }
                    saidaPedida = args[i];
                }
            } else if (caminho != null) {
                return uso(erros);
            } else {
                caminho = arg;
            }
        }

        String nome = caminho != null ? caminho : "exemplo.tel";
        PastaDoSketch sketch = null;
        if (saidaPedida != null) {
            sketch = new PastaDoSketch(Path.of(saidaPedida), Path.of(nome));
            try {
                sketch.apagarAnterior();
            } catch (IOException e) {
                erros.printf("%s: não foi possível apagar o resultado anterior: %s%n", nome, descrever(e));
                return 1;
            }
        }
        String fonte;
        try {
            fonte = lerUtf8Estrito(caminho != null ? Files.readAllBytes(Path.of(caminho)) : lerExemplo());
        } catch (IOException e) {
            erros.printf("%s: erro de leitura: %s%n", nome, descrever(e));
            return 1;
        }
        return analisar(modo, new AnaliseSintatica(fonte, nome, erros), sketch, saida, erros);
    }

    // 'sketch' só existe com --saida.
    private static int analisar(Modo modo, AnaliseSintatica analise, PastaDoSketch sketch, PrintStream saida,
            PrintStream erros) {
        if (modo == Modo.TOKENS) {
            imprimirTokens(analise.tokens(), saida);
            if (analise.errosLexicos() == 0) {
                return 0;
            }
        }
        Optional<TelerinParser.ProgramaContext> arvore = analise.programa();
        if (arvore.isEmpty()) {
            return 1;
        }
        switch (modo) {
            case SINTATICO -> new ArvoreSintatica(analise.parser(), saida).imprimir(arvore.get());
            case LISP -> saida.println(arvore.get().toStringTree(analise.parser()));
            case AST -> new ImpressoraAst(saida).imprimir(ConstrutorAst.construir(arvore.get()));
            case COMPLETO, SIMBOLOS, RI, GERAR -> {
                return analisarSemantica(modo, analise, arvore.get(), sketch, saida, erros);
            }
            case TOKENS -> throw new IllegalStateException("--tokens não chega ao parser");
        }
        return 0;
    }

    // Com erro semântico, nada sai em 'saida': o programa inválido não produz resultado utilizável.
    private static int analisarSemantica(Modo modo, AnaliseSintatica analise,
            TelerinParser.ProgramaContext arvore, PastaDoSketch sketch, PrintStream saida, PrintStream erros) {
        Programa programa = ConstrutorAst.construir(arvore);
        ResultadoSemantico resultado = AnalisadorSemantico.analisar(programa);
        if (!resultado.semErros()) {
            resultado.problemas().forEach(problema -> erros.println(problema.formatar(analise.nome())));
            erros.printf("%d erro(s) semântico(s) em %s%n", resultado.problemas().size(), analise.nome());
            return 1;
        }
        switch (modo) {
            case SIMBOLOS -> new TabelaDeSimbolos(programa, resultado.nomes()).imprimir(saida);
            case RI -> new ImpressoraRi(saida).imprimir(Tradutor.traduzir(programa, resultado));
            case GERAR -> {
                return gravar(sketch, GeradorCpp.gerar(Tradutor.traduzir(programa, resultado)), saida, erros);
            }
            default -> new ArvoreSintatica(analise.parser(), saida).imprimir(arvore);
        }
        return 0;
    }

    private static int gravar(PastaDoSketch sketch, String codigo, PrintStream saida, PrintStream erros) {
        try {
            sketch.gravar(codigo);
        } catch (IOException e) {
            erros.printf("%s: erro de gravação: %s%n", sketch.ino(), descrever(e));
            return 1;
        }
        saida.println(sketch.ino());
        return 0;
    }

    // A mensagem de várias exceções de arquivo é só o caminho; a classe é que diz o que houve.
    private static String descrever(IOException e) {
        return e instanceof FileSystemException ? e.getClass().getSimpleName() + ": " + e.getMessage() : e.getMessage();
    }

    private static Optional<Modo> modoDe(String opcao) {
        return Arrays.stream(Modo.values()).filter(modo -> modo.opcao.equals(opcao)).findFirst();
    }

    private static int uso(PrintStream erros) {
        erros.println("uso: Main [--tokens | --sintatico | --lisp | --ast | --simbolos | --ri | --saida pasta]"
                + " [arquivo.tel]");
        return 2;
    }

    private static byte[] lerExemplo() throws IOException {
        try (InputStream stream = Main.class.getResourceAsStream(EXEMPLO)) {
            if (stream == null) {
                throw new IOException("recurso " + EXEMPLO + " não encontrado");
            }
            return stream.readAllBytes();
        }
    }

    // Byte UTF-8 malformado é erro de leitura, não vira U+FFFD.
    private static String lerUtf8Estrito(byte[] bytes) throws IOException {
        CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
        try {
            CharBuffer texto = decoder.decode(ByteBuffer.wrap(bytes));
            return texto.toString();
        } catch (CharacterCodingException e) {
            throw new IOException("UTF-8 malformado " + localizarByteInvalido(bytes), e);
        }
    }

    private static String localizarByteInvalido(byte[] bytes) {
        CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
        ByteBuffer entrada = ByteBuffer.wrap(bytes);
        CharBuffer saida = CharBuffer.allocate(bytes.length + 1);
        decoder.decode(entrada, saida, true);
        saida.flip();
        String lido = saida.toString();
        int linha = 1;
        int coluna = 1;
        for (int i = 0; i < lido.length(); ) {
            int cp = lido.codePointAt(i);
            i += Character.charCount(cp);
            if (cp == '\n' || (cp == '\r' && (i >= lido.length() || lido.charAt(i) != '\n'))) {
                linha++;
                coluna = 1;
            } else if (cp != '\r' && !(cp == 0xFEFF && i == 1)) {
                coluna++;
            }
        }
        return String.format("na linha %d, coluna %d (byte 0x%02X)",
                linha, coluna, bytes[entrada.position()] & 0xFF);
    }

    private static void imprimirTokens(CommonTokenStream tokens, PrintStream saida) {
        for (Token token : tokens.getTokens()) {
            String texto = token.getType() == Token.EOF ? "" : "'" + visivel(token.getText()) + "'";
            saida.printf("%7s  %-20s %s%n",
                    token.getLine() + ":" + (token.getCharPositionInLine() + 1),
                    TelerinLexer.VOCABULARY.getSymbolicName(token.getType()),
                    texto);
        }
    }

    private static String visivel(String texto) {
        StringBuilder sb = new StringBuilder();
        texto.codePoints().forEach(cp -> {
            switch (cp) {
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (Character.isISOControl(cp) || cp == 0xFEFF || cp == 0x00A0) {
                        sb.append(String.format("\\u{%04X}", cp));
                    } else {
                        sb.appendCodePoint(cp);
                    }
                }
            }
        });
        return sb.toString();
    }
}
