package br.com.fiap.oficina.application.ordemservico;

import br.com.fiap.oficina.domain.ordemservico.OrdemServicoRepository;
import br.com.fiap.oficina.domain.ordemservico.TempoMedioDeExecucao;

public class CalcularTempoMedioExecucao {

    private static final double MILISSEGUNDOS_POR_MINUTO = 60_000.0;

    private final OrdemServicoRepository ordens;

    public CalcularTempoMedioExecucao(OrdemServicoRepository ordens) {
        this.ordens = ordens;
    }

    public TempoMedioExecucaoDTO executar() {
        TempoMedioDeExecucao tempoMedio = ordens.tempoMedioDeExecucao();
        if (tempoMedio.ordens() == 0) {
            return new TempoMedioExecucaoDTO(null, 0);
        }
        return new TempoMedioExecucaoDTO(tempoMedio.media().toMillis() / MILISSEGUNDOS_POR_MINUTO,
                tempoMedio.ordens());
    }
}
