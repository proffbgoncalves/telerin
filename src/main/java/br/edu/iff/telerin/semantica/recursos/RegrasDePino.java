package br.edu.iff.telerin.semantica.recursos;

import static java.util.Objects.requireNonNull;

import br.edu.iff.telerin.ast.AcessoVetor;
import br.edu.iff.telerin.ast.Chamada;
import br.edu.iff.telerin.ast.Expressao;
import br.edu.iff.telerin.ast.Leitura;
import br.edu.iff.telerin.ast.No;
import br.edu.iff.telerin.ast.Nome;
import br.edu.iff.telerin.ast.Pino;
import br.edu.iff.telerin.ast.Recurso;
import br.edu.iff.telerin.semantica.nomes.ConversorDeTipos;
import br.edu.iff.telerin.semantica.tipo.Basico;
import br.edu.iff.telerin.semantica.tipo.Capacidade;
import br.edu.iff.telerin.semantica.tipo.TipoInteiro;
import br.edu.iff.telerin.semantica.tipos.VerificadorTipos.Sessao;
import java.math.BigInteger;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

// Regras das declarações de hauda (seções 19 e 22.5): faixa do pino, qual construtor de pino serve
// a qual recurso, valor inicial, PWM, pinos da serial e conflito de pino físico.
//
// Quem é dono de cada mensagem do valor inicial: esta classe confere só o que a passada de tipos
// não sabe (valor presente, ausente em entrada, "fechado": sem nomes, chamadas nem leituras) e
// entrega a tipagem à sessão. Com o valor fechado, exigir(NIVEL) ou exigir(CANAT_MIN) dá o tipo, a
// faixa e a mensagem (Tipos incompatíveis, Valor fora da faixa...): nenhuma mensagem é repetida aqui.
final class RegrasDePino {

    private static final int ULTIMO_PINO_DIGITAL = 69;
    private static final int ULTIMO_CANAL_ANALOGICO = 15;
    // A0 é o pino físico 54: leper(54) e leper_duinë(0) são o mesmo pino.
    private static final int PINO_FISICO_DE_A0 = 54;
    private static final int ULTIMO_PINO_DA_SERIAL = 1;

    private final Sessao sessao;
    private final Relator relator;

    RegrasDePino(Sessao sessao, Relator relator) {
        this.sessao = requireNonNull(sessao, "sessao");
        this.relator = requireNonNull(relator, "relator");
    }

    // 'usaSerial' reserva os pinos físicos 0 e 1 (UART0).
    void verificar(List<Recurso> recursos, boolean usaSerial) {
        Map<Integer, Recurso> ocupados = new HashMap<>();
        for (Recurso recurso : recursos) {
            Capacidade capacidade = ConversorDeTipos.capacidade(recurso.tipo().base());
            this.verificarValorInicial(recurso, capacidade);
            this.verificarPino(recurso, capacidade, usaSerial, ocupados);
        }
    }

    // ---- pino ----

    private void verificarPino(Recurso recurso, Capacidade capacidade, boolean usaSerial,
                               Map<Integer, Recurso> ocupados) {
        Pino pino = recurso.pino();
        OptionalInt numero = this.numeroNaFaixa(pino);
        boolean serve = this.construtorServe(recurso, capacidade);
        // Pino fora da faixa ou do tipo errado já tem o seu erro: sem mais mensagens em cascata.
        if (numero.isEmpty() || !serve) {
            return;
        }
        int n = numero.getAsInt();
        boolean digital = pino.tipo() == Pino.Tipo.DIGITAL;
        if (capacidade == Capacidade.SAIDA_PWM && !temPwm(n)) {
            this.relator.reportar(pino.numero(),
                    "Pino sem PWM: " + n + " (duinë_car aceita 2 a 13 ou 44 a 46)");
        }
        if (usaSerial && digital && n <= ULTIMO_PINO_DA_SERIAL) {
            this.relator.reportar(pino.numero(),
                    "Pino reservado pela serial: " + n + " (os pinos 0 e 1 são da UART0)");
        }
        this.registrarPinoFisico(recurso, digital ? n : PINO_FISICO_DE_A0 + n, ocupados);
    }

    private OptionalInt numeroNaFaixa(Pino pino) {
        boolean digital = pino.tipo() == Pino.Tipo.DIGITAL;
        int maximo = digital ? ULTIMO_PINO_DIGITAL : ULTIMO_CANAL_ANALOGICO;
        BigInteger valor = pino.numero().valor();
        if (valor.signum() >= 0 && valor.compareTo(BigInteger.valueOf(maximo)) <= 0) {
            return OptionalInt.of(valor.intValueExact());
        }
        String assunto = digital ? "Pino digital inválido: " : "Canal analógico inválido: ";
        this.relator.reportar(pino.numero(),
                assunto + valor + " (" + pino.tipo().palavra() + " aceita de 0 a " + maximo + ")");
        return OptionalInt.empty();
    }

    // leper serve aos digitais e ao PWM; leper_duinë serve só a duinë_mapa.
    private boolean construtorServe(Recurso recurso, Capacidade capacidade) {
        boolean analogico = recurso.pino().tipo() == Pino.Tipo.ANALOGICO;
        boolean entradaAnalogica = capacidade == Capacidade.ENTRADA_ANALOGICA;
        if (analogico && !entradaAnalogica) {
            this.relator.reportar(recurso.pino(), "leper_duinë só serve a duinë_mapa: " + recurso.nome().texto());
            return false;
        }
        if (!analogico && entradaAnalogica) {
            this.relator.reportar(recurso.pino(), "duinë_mapa exige leper_duinë: " + recurso.nome().texto());
            return false;
        }
        return true;
    }

    private static boolean temPwm(int pino) {
        return (pino >= 2 && pino <= 13) || (pino >= 44 && pino <= 46);
    }

    // Dois recursos no mesmo pino físico conflitam; o segundo é o que recebe o erro.
    private void registrarPinoFisico(Recurso recurso, int fisico, Map<Integer, Recurso> ocupados) {
        Recurso anterior = ocupados.putIfAbsent(fisico, recurso);
        if (anterior != null) {
            this.relator.reportar(recurso.pino(), "Conflito de pino físico " + fisico + ": "
                    + recurso.nome().texto() + " usa o mesmo pino de " + anterior.nome().texto());
        }
    }

    // ---- valor inicial ----

    private void verificarValorInicial(Recurso recurso, Capacidade capacidade) {
        switch (capacidade) {
            case SAIDA_DIGITAL -> this.exigirNivelInicial(recurso);
            case SAIDA_PWM -> this.exigirPwmInicial(recurso);
            case ENTRADA_DIGITAL, ENTRADA_PULLUP, ENTRADA_ANALOGICA ->
                    recurso.valorInicial().ifPresent(valor -> this.relator.reportar(valor,
                            "Entrada não admite valor inicial: " + recurso.nome().texto()));
        }
    }

    // Fechado e de tipo duimë_dammë só pode ser o literal duimë ou dammë.
    private void exigirNivelInicial(Recurso recurso) {
        Optional<Expressao> valor = recurso.valorInicial();
        if (valor.isEmpty()) {
            this.relator.reportar(recurso.nome(), "Valor inicial obrigatório: " + recurso.nome().texto()
                    + " (leper_car exige duimë ou dammë)");
        } else if (this.fechada(valor.get(), recurso)) {
            this.sessao.exigir(valor.get(), Basico.NIVEL);
        }
    }

    // O contexto canat_min dá a faixa de 0 a 255 e a mensagem de faixa. A última checagem é uma
    // salvaguarda: valor fechado e de tipo inteiro é constante, então só dispararia se a passada
    // de tipos deixasse de calcular alguma operação pura.
    private void exigirPwmInicial(Recurso recurso) {
        Optional<Expressao> valor = recurso.valorInicial();
        if (valor.isEmpty()) {
            this.relator.reportar(recurso.nome(), "Valor inicial obrigatório: " + recurso.nome().texto()
                    + " (duinë_car exige um canat_min de 0 a 255)");
            return;
        }
        if (!this.fechada(valor.get(), recurso) || this.sessao.exigir(valor.get(), TipoInteiro.CANAT_MIN).erro()) {
            return;
        }
        // salvaguarda: hoje a sessão sempre calcula uma expressão fechada que coube em canat_min, então
        // esta mensagem não é alcançável; fica para não aceitar em silêncio se a sessão deixar de calcular
        if (this.sessao.constanteInteira(valor.get()).isEmpty()) {
            this.relator.reportar(valor.get(),
                    "Valor inicial de duinë_car deve ser um inteiro constante: " + recurso.nome().texto());
        }
    }

    // O valor inicial roda antes de qualquer global: sem nomes, chamadas nem leituras (seção 22.2).
    private boolean fechada(Expressao valor, Recurso recurso) {
        boolean aberta = Percurso.nos(valor).stream().anyMatch(RegrasDePino::dependeDoPrograma);
        if (aberta) {
            this.relator.reportar(valor, "Valor inicial de recurso deve ser fechado, sem nomes, chamadas nem leituras: "
                    + recurso.nome().texto());
        }
        return !aberta;
    }

    private static boolean dependeDoPrograma(No no) {
        return no instanceof Nome || no instanceof AcessoVetor || no instanceof Chamada || no instanceof Leitura;
    }
}
