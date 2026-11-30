package br.com.fiap.oficina.application.ordemservico;

import br.com.fiap.oficina.domain.ordemservico.CadastroDeClientes;
import br.com.fiap.oficina.domain.ordemservico.EstoqueDeItens;
import br.com.fiap.oficina.domain.ordemservico.NotificacaoDeStatus;
import br.com.fiap.oficina.domain.ordemservico.OrdemServico;
import br.com.fiap.oficina.domain.ordemservico.OrdemServicoRepository;
import java.time.Clock;

public class AprovarOrcamento {

    private final OrdensDoTitular ordensDoTitular;
    private final EstoqueDeItens estoque;
    private final RegistroDeMudancaDeStatus registro;
    private final Clock clock;

    public AprovarOrcamento(OrdemServicoRepository ordens, CadastroDeClientes clientes, EstoqueDeItens estoque,
            NotificacaoDeStatus notificacao, Clock clock) {
        this.ordensDoTitular = new OrdensDoTitular(ordens, clientes);
        this.estoque = estoque;
        this.registro = new RegistroDeMudancaDeStatus(ordens, notificacao);
        this.clock = clock;
    }

    public OrdemServicoDTO executar(Long ordemId, String cpfCnpj) {
        OrdemServico ordem = ordensDoTitular.obter(ordemId, cpfCnpj);
        ordem.aprovar(clock.instant());
        estoque.baixar(ordem.getItens());
        return registro.registrar(ordem);
    }
}
