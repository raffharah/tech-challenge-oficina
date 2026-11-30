package br.com.fiap.oficina.application.ordemservico;

import br.com.fiap.oficina.domain.NaoEncontradoException;
import br.com.fiap.oficina.domain.ordemservico.CadastroDeClientes;
import br.com.fiap.oficina.domain.ordemservico.OrdemServico;
import br.com.fiap.oficina.domain.ordemservico.OrdemServicoRepository;

// OS de outro titular responde igual a OS inexistente, para não revelar quais números existem
final class OrdensDoTitular {

    private final OrdemServicoRepository ordens;
    private final CadastroDeClientes clientes;

    OrdensDoTitular(OrdemServicoRepository ordens, CadastroDeClientes clientes) {
        this.ordens = ordens;
        this.clientes = clientes;
    }

    OrdemServico obter(Long ordemId, String cpfCnpj) {
        String titular = clientes.normalizarCpfCnpj(cpfCnpj);
        return ordens.buscarPorId(ordemId).filter(o -> o.getCpfCnpj().equals(titular))
                .orElseThrow(() -> new NaoEncontradoException("ORDEM_SERVICO_NAO_ENCONTRADA",
                        "Ordem de servico nao encontrada"));
    }
}
