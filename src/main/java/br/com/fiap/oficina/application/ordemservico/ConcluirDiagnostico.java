package br.com.fiap.oficina.application.ordemservico;

import br.com.fiap.oficina.domain.ordemservico.NotificacaoDeStatus;
import br.com.fiap.oficina.domain.ordemservico.OrdemServico;
import br.com.fiap.oficina.domain.ordemservico.OrdemServicoRepository;
import java.time.Clock;

public class ConcluirDiagnostico {

    private final OrdemServicoRepository ordens;
    private final RegistroDeMudancaDeStatus registro;
    private final Clock clock;

    public ConcluirDiagnostico(OrdemServicoRepository ordens, NotificacaoDeStatus notificacao, Clock clock) {
        this.ordens = ordens;
        this.registro = new RegistroDeMudancaDeStatus(ordens, notificacao);
        this.clock = clock;
    }

    public OrdemServicoDTO executar(Long ordemId) {
        OrdemServico ordem = ordens.obterPorId(ordemId);
        ordem.concluirDiagnostico(clock.instant());
        return registro.registrar(ordem);
    }
}
