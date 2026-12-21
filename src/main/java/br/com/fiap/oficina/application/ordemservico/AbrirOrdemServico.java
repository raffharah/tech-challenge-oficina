package br.com.fiap.oficina.application.ordemservico;

import br.com.fiap.oficina.domain.NaoEncontradoException;
import br.com.fiap.oficina.domain.ordemservico.CadastroDeClientes;
import br.com.fiap.oficina.domain.ordemservico.EstoqueDeItens;
import br.com.fiap.oficina.domain.ordemservico.ItemSolicitado;
import br.com.fiap.oficina.domain.ordemservico.NotificacaoDeStatus;
import br.com.fiap.oficina.domain.ordemservico.OrdemServico;
import br.com.fiap.oficina.domain.ordemservico.OrdemServicoRepository;
import br.com.fiap.oficina.domain.ordemservico.Servico;
import br.com.fiap.oficina.domain.ordemservico.ServicoRepository;
import br.com.fiap.oficina.domain.ordemservico.VeiculoIdentificado;
import java.time.Clock;
import java.util.List;

public class AbrirOrdemServico {

    private final CadastroDeClientes clientes;
    private final ServicoRepository servicos;
    private final EstoqueDeItens estoque;
    private final RegistroDeMudancaDeStatus registro;
    private final Clock clock;

    public AbrirOrdemServico(OrdemServicoRepository ordens, CadastroDeClientes clientes, ServicoRepository servicos,
            EstoqueDeItens estoque, NotificacaoDeStatus notificacao, Clock clock) {
        this.clientes = clientes;
        this.servicos = servicos;
        this.estoque = estoque;
        this.registro = new RegistroDeMudancaDeStatus(ordens, notificacao);
        this.clock = clock;
    }

    public OrdemServicoDTO executar(AbrirOrdemServicoDTO dto) {
        // Serviços e itens primeiro: catálogo inexistente falha antes de cadastrar cliente ou veículo
        List<Servico> servicosSolicitados = servicosSolicitados(dto);
        List<ItemSolicitado> itensSolicitados = itensSolicitados(dto);
        VeiculoIdentificado veiculo = clientes.identificarOuCadastrar(dto.cliente(), dto.veiculo());
        OrdemServico ordem = OrdemServico.abrir(veiculo, servicosSolicitados, itensSolicitados, clock.instant());
        return registro.registrar(ordem);
    }

    private List<Servico> servicosSolicitados(AbrirOrdemServicoDTO dto) {
        return dto.servicos().stream()
                .map(id -> servicos.buscarPorId(id).orElseThrow(
                        () -> new NaoEncontradoException("SERVICO_NAO_ENCONTRADO", "Servico nao encontrado")))
                .toList();
    }

    private List<ItemSolicitado> itensSolicitados(AbrirOrdemServicoDTO dto) {
        return dto.itens().stream()
                .map(item -> new ItemSolicitado(estoque.cotar(item.itemId()), item.quantidade()))
                .toList();
    }
}
