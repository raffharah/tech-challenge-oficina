package br.com.fiap.oficina.domain.ordemservico;

import java.time.Duration;

// Média do tempo de execução (AD-005) das OS que já passaram por FINALIZADA; sem OS, a média é nula
public record TempoMedioDeExecucao(Duration media, int ordens) {

    public static TempoMedioDeExecucao semOrdens() {
        return new TempoMedioDeExecucao(null, 0);
    }
}
