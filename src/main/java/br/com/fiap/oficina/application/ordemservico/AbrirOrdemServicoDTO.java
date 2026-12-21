package br.com.fiap.oficina.application.ordemservico;

import br.com.fiap.oficina.domain.ordemservico.DadosDoCliente;
import br.com.fiap.oficina.domain.ordemservico.DadosDoVeiculo;
import java.util.List;

public record AbrirOrdemServicoDTO(DadosDoCliente cliente, DadosDoVeiculo veiculo, List<Long> servicos,
        List<ItemSolicitadoDTO> itens) {

    public record ItemSolicitadoDTO(Long itemId, int quantidade) {
    }
}
