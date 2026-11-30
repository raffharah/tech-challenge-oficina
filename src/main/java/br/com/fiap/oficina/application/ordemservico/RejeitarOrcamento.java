package br.com.fiap.oficina.application.ordemservico;

import br.com.fiap.oficina.domain.ordemservico.CadastroDeClientes;
import br.com.fiap.oficina.domain.ordemservico.NotificacaoDeStatus;
import br.com.fiap.oficina.domain.ordemservico.OrdemServico;
import br.com.fiap.oficina.domain.ordemservico.OrdemServicoRepository;
import java.time.Clock;

public class RejeitarOrcamento {

    private final OrdensDoTitular ordensDoTitular;
    private final RegistroDeMudancaDeStatus registro;
    private final Clock clock;

    public RejeitarOrcamento(OrdemServicoRepository ordens, CadastroDeClientes clientes,
            NotificacaoDeStatus notificacao, Clock clock) {
        this.ordensDoTitular = new OrdensDoTitular(ordens, clientes);
        this.registro = new RegistroDeMudancaDeStatus(ordens, notificacao);
        this.clock = clock;
    }

    public OrdemServicoDTO executar(Long ordemId, String cpfCnpj) {
        OrdemServico ordem = ordensDoTitular.obter(ordemId, cpfCnpj);
        ordem.rejeitar(clock.instant());
        return registro.registrar(ordem);
    }
}
