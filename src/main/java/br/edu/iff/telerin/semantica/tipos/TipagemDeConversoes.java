package br.edu.iff.telerin.semantica.tipos;

import br.edu.iff.telerin.ast.Conversao;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.ast.Inteiro;
import br.edu.iff.telerin.ast.OperacaoBits;
import br.edu.iff.telerin.semantica.constantes.AvaliadorConstante;
import br.edu.iff.telerin.semantica.constantes.NumeroEmMensagem;
import br.edu.iff.telerin.semantica.constantes.ValorConstante;
import br.edu.iff.telerin.semantica.nomes.ConversorDeTipos.Uso;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import br.edu.iff.telerin.semantica.tipos.VerificadorTipos.Sessao;
import java.math.BigInteger;
import java.util.Optional;

// Conversões explícitas tipo(expr) (seções 6.1.2 e 22.3) e operações por bit (seção 9.1).
// Nenhuma das duas deixa o contexto de fora entrar no operando: a conversão tipa o operando
// sozinho (numeral vira canat) e os dados dos bits têm o contexto canat_min<w> da própria
// operação.
final class TipagemDeConversoes {

    private final Sessao sessao;

    TipagemDeConversoes(Sessao sessao) {
        this.sessao = sessao;
    }

    // ---- conversão ----

    TipoSemantico conversao(Conversao conversao) {
        // o conversor reporta largura inválida (canat<7>(x)); para o resto o uso é indiferente
        TipoSemantico destino = this.sessao.conversor().converter(conversao.destino(), Uso.VARIAVEL_LOCAL);
        TipoSemantico origem = this.sessao.tipoDe(conversao.operando(), Contexto.SEM_CONTEXTO);
        if (destino.erro() || origem.erro()) {
            return Basico.ERRO;
        }
        // só existem conversões entre inteiros e duinë
        if (!numerico(origem)) {
            return this.sessao.erro(conversao, "Conversão incompatível: " + origem + " para " + destino);
        }
        Optional<ValorConstante> valor = this.sessao.valorConstante(conversao.operando());
        if (valor.isEmpty()) {
            return destino;
        }
        return this.sessao.concluir(conversao, destino, AvaliadorConstante.converter(valor.get(), destino));
    }

    private static boolean numerico(TipoSemantico tipo) {
        return tipo instanceof TipoInteiro || tipo == Basico.REAL;
    }

    // ---- operações por bit ----

    TipoSemantico bits(OperacaoBits operacao) {
        Optional<TipoInteiro> dado = this.tipoDosDados(operacao.largura());
        boolean falhou = dado.isEmpty();
        falhou |= this.dado(operacao.primeiro(), dado).erro();
        if (operacao.segundo().isPresent()) {
            Expressao segundo = operacao.segundo().get();
            TipoSemantico tipo = operacao.operador().deslocamento()
                    ? this.contagem(segundo, dado)
                    : this.dado(segundo, dado);
            falhou |= tipo.erro();
        }
        if (falhou) {
            return Basico.ERRO;
        }
        return this.avaliar(operacao, dado.get());
    }

    // Largura 8, 16 ou 32 e valores canat_min<w>.
    private Optional<TipoInteiro> tipoDosDados(Inteiro largura) {
        BigInteger valor = largura.valor();
        if (valor.bitLength() > 31 || !TipoInteiro.larguraValida(valor.intValueExact())) {
            this.sessao.reportar(largura, "Largura inválida: " + NumeroEmMensagem.de(valor));
            return Optional.empty();
        }
        return Optional.of(new TipoInteiro(false, valor.intValueExact()));
    }

    // Dado da operação: numeral adota canat_min<w>; qualquer outro tipo tem de ser exatamente ele.
    // Sem largura válida só se tipa o operando, para os erros dele aparecerem.
    private TipoSemantico dado(Expressao expressao, Optional<TipoInteiro> tipo) {
        if (tipo.isEmpty()) {
            this.sessao.tipoDe(expressao);
            return Basico.ERRO;
        }
        return this.sessao.exigir(expressao, tipo.get());
    }

    // A quantidade de posições aceita qualquer inteiro (um numeral vira canat). Se for
    // constante, tem de estar em 0..w-1 mesmo que o valor deslocado não seja constante (B-SHIFT).
    private TipoSemantico contagem(Expressao expressao, Optional<TipoInteiro> dado) {
        TipoSemantico tipo = this.sessao.tipoDe(expressao);
        if (tipo.erro()) {
            return tipo;
        }
        if (!(tipo instanceof TipoInteiro)) {
            return this.sessao.erro(expressao, "Contagem de deslocamento deve ser inteira: " + tipo);
        }
        Optional<BigInteger> quantidade = this.sessao.constanteInteira(expressao);
        if (quantidade.isPresent() && dado.isPresent()) {
            Optional<String> invalido = AvaliadorConstante.deslocamentoInvalido(dado.get().largura(), quantidade.get());
            if (invalido.isPresent()) {
                return this.sessao.erro(expressao, invalido.get());
            }
        }
        return tipo;
    }

    // Só calcula se todos os operandos forem constantes.
    private TipoSemantico avaliar(OperacaoBits operacao, TipoInteiro tipo) {
        Optional<ValorConstante> primeiro = this.sessao.valorConstante(operacao.primeiro());
        Optional<ValorConstante> segundo = operacao.segundo().flatMap(this.sessao::valorConstante);
        if (primeiro.isEmpty() || (operacao.segundo().isPresent() && segundo.isEmpty())) {
            return tipo;
        }
        return this.sessao.concluir(operacao, tipo, AvaliadorConstante.operacaoBits(
                operacao.operador(), tipo.largura(), primeiro.get(), segundo));
    }
}
