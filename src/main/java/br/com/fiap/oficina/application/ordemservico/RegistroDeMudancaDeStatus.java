package br.com.fiap.oficina.application.ordemservico;

import br.com.fiap.oficina.domain.ordemservico.NotificacaoDeStatus;
import br.com.fiap.oficina.domain.ordemservico.OrdemServico;
import br.com.fiap.oficina.domain.ordemservico.OrdemServicoRepository;

// Fim comum dos casos de uso que mudam o status: grava a OS, avisa o titular e devolve o DTO
final class RegistroDeMudancaDeStatus {

    private final OrdemServicoRepository ordens;
    private final NotificacaoDeStatus notificacao;

    RegistroDeMudancaDeStatus(OrdemServicoRepository ordens, NotificacaoDeStatus notificacao) {
        this.ordens = ordens;
        this.notificacao = notificacao;
    }

    OrdemServicoDTO registrar(OrdemServico ordem) {
        OrdemServico salva = ordens.salvar(ordem);
        notificacao.notificar(salva);
        return OrdemServicoDTO.de(salva);
    }
}
