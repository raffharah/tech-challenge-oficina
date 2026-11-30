package br.com.fiap.oficina.application.ordemservico;

import br.com.fiap.oficina.domain.ordemservico.CadastroDeClientes;
import br.com.fiap.oficina.domain.ordemservico.OrdemServicoRepository;

public class ConsultarAndamento {

    private final OrdensDoTitular ordensDoTitular;

    public ConsultarAndamento(OrdemServicoRepository ordens, CadastroDeClientes clientes) {
        this.ordensDoTitular = new OrdensDoTitular(ordens, clientes);
    }

    public OrdemServicoDTO executar(Long ordemId, String cpfCnpj) {
        return OrdemServicoDTO.de(ordensDoTitular.obter(ordemId, cpfCnpj));
    }
}
