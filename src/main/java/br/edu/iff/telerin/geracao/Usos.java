package br.edu.iff.telerin.geracao;

import br.edu.iff.telerin.ri.Instrucao;
import br.edu.iff.telerin.ri.Operacao;
import br.edu.iff.telerin.ri.Valor;
import br.edu.iff.telerin.ri.Variavel;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Quais variáveis de um corpo são lidas e quais mudam depois de criadas. (Variavel compara por
// identidade, então duas homônimas em blocos irmãos não se confundem.)
final class Usos {

    private final Set<Variavel> lidas = new HashSet<>();
    private final Set<Variavel> atribuidas = new HashSet<>();

    Usos(List<Instrucao> corpo) {
        Passos.todos(corpo).forEach(this::instrucao);
    }

    boolean lida(Variavel variavel) {
        return this.lidas.contains(variavel);
    }

    boolean atribuida(Variavel variavel) {
        return this.atribuidas.contains(variavel);
    }

    private void instrucao(Instrucao instrucao) {
        switch (instrucao) {
            case Instrucao.Calcula calcula -> this.operacao(calcula.operacao());
            case Instrucao.Declara declara -> this.ler(declara.valor());
            case Instrucao.Atribui atribui -> {
                this.atribuidas.add(atribui.destino());
                this.ler(atribui.valor());
            }
            case Instrucao.AtribuiElemento atribui -> {
                this.atribuidas.add(atribui.vetor());
                this.ler(atribui.indice(), atribui.valor());
            }
            case Instrucao.Executa executa -> this.operacao(executa.chamada());
            case Instrucao.Decisao decisao -> this.ler(decisao.condicao());
            case Instrucao.SaiSeNao teste -> this.ler(teste.condicao());
            case Instrucao.Retorna retorna -> retorna.valor().ifPresent(this::ler);
            case Instrucao.Imprime imprime -> this.ler(imprime.valor());
            case Instrucao.EscreveByte escreve -> this.ler(escreve.valor());
            case Instrucao.EscreveDigital escreve -> this.ler(escreve.recurso(), escreve.valor());
            case Instrucao.EscrevePwm escreve -> this.ler(escreve.recurso(), escreve.valor());
            case Instrucao.Espera espera -> this.ler(espera.duracao());
            case Instrucao.Escopo escopo -> { }
            case Instrucao.Laco laco -> { }
            case Instrucao.Interrompe interrompe -> { }
            case Instrucao.Continua continua -> { }
            case Instrucao.IniciaSerial inicia -> { }
        }
    }

    private void operacao(Operacao operacao) {
        switch (operacao) {
            case Operacao.Aritmetica aritmetica -> this.ler(aritmetica.esquerda(), aritmetica.direita());
            case Operacao.Comparacao comparacao -> this.comparacao(comparacao);
            case Operacao.Negativo negativo -> this.ler(negativo.valor());
            case Operacao.NaoLogico nao -> this.ler(nao.valor());
            case Operacao.Conversao conversao -> this.ler(conversao.valor());
            case Operacao.Bits bits -> {
                this.ler(bits.primeiro());
                bits.segundo().ifPresent(this::ler);
            }
            case Operacao.Indice indice -> this.ler(indice.valor());
            case Operacao.Elemento elemento -> this.ler(elemento.vetor(), elemento.indice());
            case Operacao.Lista lista -> lista.elementos().forEach(this::ler);
            case Operacao.Copia copia -> this.ler(copia.valor());
            case Operacao.Contagem contagem -> this.ler(contagem.valor());
            case Operacao.Presenca presenca -> this.ler(presenca.opcional());
            case Operacao.Conteudo conteudo -> this.ler(conteudo.opcional());
            case Operacao.LeituraDigital leitura -> this.ler(leitura.recurso());
            case Operacao.LeituraAnalogica leitura -> this.ler(leitura.recurso());
            case Operacao.Chamada chamada -> chamada.argumentos().forEach(this::ler);
            case Operacao.LeituraSerial leitura -> { }
            case Operacao.Relogio relogio -> { }
        }
    }

    // x == x sai como constante, sem ler x.
    private void comparacao(Operacao.Comparacao comparacao) {
        if (!comparacao.esquerda().equals(comparacao.direita())) {
            this.ler(comparacao.esquerda(), comparacao.direita());
        }
    }

    private void ler(Valor... valores) {
        for (Valor valor : valores) {
            if (valor instanceof Variavel variavel) {
                this.lidas.add(variavel);
            }
        }
    }
}
