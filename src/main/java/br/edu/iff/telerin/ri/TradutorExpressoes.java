package br.edu.iff.telerin.ri;

import br.edu.iff.telerin.ast.AcessoVetor;
import br.edu.iff.telerin.ast.Binaria;
import br.edu.iff.telerin.ast.Chamada;
import br.edu.iff.telerin.ast.Conversao;
import br.edu.iff.telerin.ast.Duracao;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.ast.Leitura;
import br.edu.iff.telerin.ast.ListaVetor;
import br.edu.iff.telerin.ast.Literal;
import br.edu.iff.telerin.ast.Nome;
import br.edu.iff.telerin.ast.OperacaoBits;
import br.edu.iff.telerin.ast.Posicao;
import br.edu.iff.telerin.ast.Unaria;
import br.edu.iff.telerin.semantica.recursos.Percurso;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipo.TipoSemantico;
import br.edu.iff.telerin.semantica.tipo.Vetor;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// Desmonta uma expressão em instruções, na ordem em que a norma manda avaliar (22.1): cada operando
// uma vez, da esquerda para a direita, e o segundo de ye/heco_ye só quando ele decide o resultado.
// As instruções vão para o fim de 'saida' e o valor devolvido já pode ser lido depois delas.
// Um tradutor por rotina: os temporários são numerados dentro dela.
final class TradutorExpressoes {

    private final Ambiente ambiente;
    private int temporarios;

    TradutorExpressoes(Ambiente ambiente) {
        this.ambiente = ambiente;
    }

    Valor avaliar(Expressao expressao, List<Instrucao> saida) {
        if (expressao instanceof Nome nome) {
            return this.nome(nome);
        }
        Optional<Imediato> constante = this.ambiente.constante(expressao);
        if (constante.isPresent()) {
            return constante.get();
        }
        return switch (expressao) {
            case Nome nome -> this.nome(nome);
            case Literal literal -> throw semValor(literal);
            case Duracao duracao -> throw semValor(duracao);
            case AcessoVetor acesso -> {
                Valor indice = this.indice(acesso, saida);
                yield this.calcular(this.ambiente.tipo(acesso),
                        new Operacao.Elemento(this.ambiente.variavel(acesso.vetor()), indice), saida);
            }
            case Unaria unaria -> this.unaria(unaria, saida);
            case Binaria binaria -> binaria.operador().logico()
                    ? this.logica(binaria, saida) : this.binaria(binaria, saida);
            case Conversao conversao -> this.conversao(conversao, saida);
            case OperacaoBits bits -> this.bits(bits, saida);
            case Leitura leitura -> this.leitura(leitura, saida);
            case ListaVetor lista -> {
                Vetor tipo = (Vetor) this.ambiente.tipo(lista);
                yield this.calcular(tipo, new Operacao.Lista(tipo, this.emOrdem(lista.elementos(), saida)), saida);
            }
            case Chamada chamada -> this.calcular(this.ambiente.tipo(chamada), this.chamada(chamada, saida), saida);
        };
    }

    // A chamada pronta, com os argumentos já avaliados: quem pede decide se guarda o resultado.
    Operacao.Chamada chamada(Chamada chamada, List<Instrucao> saida) {
        return new Operacao.Chamada(chamada.funcao().texto(), this.emOrdem(chamada.argumentos(), saida));
    }

    // Avalia o índice e, se ele não for constante, confere o limite antes de qualquer acesso.
    Valor indice(AcessoVetor acesso, List<Instrucao> saida) {
        Valor indice = this.avaliar(acesso.indice(), saida);
        if (!this.ambiente.indiceNaoConferido(acesso)) {
            return indice;
        }
        int tamanho = ((Vetor) this.ambiente.tipo(acesso.vetor())).tamanho();
        return this.calcular(indice.tipo(), new Operacao.Indice(indice, tamanho,
                Falha.em(acesso.posicao(), CodigoErro.V_INDEX)), saida);
    }

    Variavel calcular(TipoSemantico tipo, Operacao operacao, List<Instrucao> saida) {
        Variavel destino = this.temporario(tipo);
        saida.add(new Instrucao.Calcula(destino, operacao));
        return destino;
    }

    private Variavel temporario(TipoSemantico tipo) {
        this.temporarios++;
        return new Variavel(String.valueOf(this.temporarios), tipo, Variavel.Especie.TEMPORARIO);
    }

    // Constante escalar ou vetorial continua pelo nome. O texto não vira variável em C++ (precisa
    // ficar na memória de programa, com F()), então o valor entra no lugar do nome.
    private Valor nome(Nome nome) {
        Optional<Imediato> constante = this.ambiente.constante(nome);
        return constante.isPresent() && constante.get().tipo() == Basico.TEXTO
                ? constante.get() : this.ambiente.variavel(nome);
    }

    // Uma global lida aqui pode mudar se um operando seguinte chamar uma função: guarda o valor de
    // agora. Os demais valores não mudam no meio de uma expressão.
    private List<Valor> emOrdem(List<Expressao> expressoes, List<Instrucao> saida) {
        List<Valor> valores = new ArrayList<>();
        for (int i = 0; i < expressoes.size(); i++) {
            Valor valor = this.avaliar(expressoes.get(i), saida);
            if (valor instanceof Variavel variavel
                    && this.podeMudar(variavel, expressoes.subList(i + 1, expressoes.size()))) {
                valor = this.calcular(valor.tipo(), new Operacao.Copia(valor), saida);
            }
            valores.add(valor);
        }
        return valores;
    }

    // O escalar global é copiado diante de qualquer chamada: a cópia custa pouco. O vetor global só
    // diante de uma chamada que pode escrever nele, direta ou indiretamente, porque copiar até 256
    // elementos pesa na memória do Mega.
    private boolean podeMudar(Variavel variavel, List<Expressao> seguintes) {
        if (!variavel.mudaEmChamada()) {
            return false;
        }
        return seguintes.stream().anyMatch(variavel.tipo() instanceof Vetor
                ? seguinte -> this.ambiente.alteradaPor(variavel, seguinte)
                : TradutorExpressoes::chama);
    }

    private static boolean chama(Expressao expressao) {
        return Percurso.nos(expressao).stream().anyMatch(Chamada.class::isInstance);
    }

    private Valor unaria(Unaria unaria, List<Instrucao> saida) {
        Valor operando = this.avaliar(unaria.operando(), saida);
        return this.calcular(operando.tipo(), switch (unaria.operador()) {
            case NEGACAO_LOGICA -> new Operacao.NaoLogico(operando);
            case MENOS -> new Operacao.Negativo(operando, operando.tipo() == Basico.REAL
                    ? Optional.empty() : falha(unaria.posicao(), CodigoErro.I_RANGE));
        }, saida);
    }

    // t = a; o segundo operando é avaliado só no ramo em que o resultado ainda depende dele.
    private Valor logica(Binaria binaria, List<Instrucao> saida) {
        Valor esquerda = this.avaliar(binaria.esquerda(), saida);
        Variavel resultado = this.temporario(Basico.LOGICO);
        saida.add(new Instrucao.Declara(resultado, esquerda));
        List<Instrucao> segundo = new ArrayList<>();
        segundo.add(new Instrucao.Atribui(resultado, this.avaliar(binaria.direita(), segundo)));
        saida.add(binaria.operador() == Binaria.Operador.E
                ? new Instrucao.Decisao(resultado, segundo, List.of())
                : new Instrucao.Decisao(resultado, List.of(), segundo));
        return resultado;
    }

    private Valor binaria(Binaria binaria, List<Instrucao> saida) {
        List<Valor> operandos = this.emOrdem(List.of(binaria.esquerda(), binaria.direita()), saida);
        Valor esquerda = operandos.get(0);
        Valor direita = operandos.get(1);
        Operacao operacao = binaria.operador().relacional()
                ? new Operacao.Comparacao(binaria.operador(), esquerda, direita)
                : new Operacao.Aritmetica(binaria.operador(), esquerda, direita,
                        falhaAritmetica(binaria, esquerda.tipo()));
        return this.calcular(this.ambiente.tipo(binaria), operacao, saida);
    }

    private static Optional<Falha> falhaAritmetica(Binaria binaria, TipoSemantico tipo) {
        Posicao posicao = binaria.posicaoOperador();
        boolean divide = binaria.operador() == Binaria.Operador.DIVISAO || binaria.operador() == Binaria.Operador.RESTO;
        if (tipo == Basico.INSTANTE) {
            return Optional.empty(); // diferença módulo 2^32
        }
        if (tipo == Basico.DURACAO) {
            return falha(posicao, CodigoErro.T_RANGE);
        }
        if (tipo == Basico.REAL) {
            return divide ? falha(posicao, CodigoErro.F_ZERO, CodigoErro.F_RANGE) : falha(posicao, CodigoErro.F_RANGE);
        }
        if (!divide) {
            return falha(posicao, CodigoErro.I_RANGE);
        }
        // Só o menor valor com sinal dividido por -1 sai da faixa (22.3); sem sinal, resta o zero.
        return ((TipoInteiro) tipo).comSinal()
                ? falha(posicao, CodigoErro.I_ZERO, CodigoErro.I_RANGE) : falha(posicao, CodigoErro.I_ZERO);
    }

    private Valor conversao(Conversao conversao, List<Instrucao> saida) {
        Valor operando = this.avaliar(conversao.operando(), saida);
        TipoSemantico destino = this.ambiente.tipo(conversao);
        if (destino.equals(operando.tipo())) {
            return operando;
        }
        Optional<Falha> falha = sempreCabe(operando.tipo(), destino)
                ? Optional.empty() : falha(conversao.posicao(), CodigoErro.I_RANGE);
        return this.calcular(destino, new Operacao.Conversao(destino, operando, falha), saida);
    }

    private static boolean sempreCabe(TipoSemantico origem, TipoSemantico destino) {
        return destino == Basico.REAL || (origem instanceof TipoInteiro de && destino instanceof TipoInteiro para
                && para.cabe(de.minimo()) && para.cabe(de.maximo()));
    }

    private Valor bits(OperacaoBits bits, List<Instrucao> saida) {
        List<Expressao> operandos = new ArrayList<>(List.of(bits.primeiro()));
        bits.segundo().ifPresent(operandos::add);
        List<Valor> valores = this.emOrdem(operandos, saida);
        Optional<Falha> falha = switch (bits.operador()) {
            case DESLOCA_ESQUERDA -> falha(bits.posicao(), CodigoErro.B_SHIFT, CodigoErro.I_RANGE);
            case DESLOCA_DIREITA -> falha(bits.posicao(), CodigoErro.B_SHIFT);
            case E_BIT, OU_BIT, XOU_BIT, COMPLEMENTO -> Optional.empty();
        };
        TipoInteiro tipo = (TipoInteiro) this.ambiente.tipo(bits);
        Optional<Valor> segundo = valores.size() > 1 ? Optional.of(valores.get(1)) : Optional.empty();
        return this.calcular(tipo, new Operacao.Bits(bits.operador(), tipo, valores.get(0), segundo, falha), saida);
    }

    private Valor leitura(Leitura leitura, List<Instrucao> saida) {
        return this.calcular(this.ambiente.tipo(leitura), switch (leitura.tipo()) {
            case DIGITAL -> new Operacao.LeituraDigital(this.recurso(leitura));
            case ANALOGICA -> new Operacao.LeituraAnalogica(this.recurso(leitura));
            case SERIAL -> new Operacao.LeituraSerial();
            case RELOGIO -> new Operacao.Relogio();
        }, saida);
    }

    private Variavel recurso(Leitura leitura) {
        return this.ambiente.variavel(leitura.recurso().orElseThrow(() -> semValor(leitura)));
    }

    private static Optional<Falha> falha(Posicao posicao, CodigoErro... codigos) {
        return Optional.of(Falha.em(posicao, codigos));
    }

    private static IllegalStateException semValor(Expressao expressao) {
        return new IllegalStateException("Expressão incompleta em " + expressao.posicao() + ": " + expressao);
    }
}
