package br.com.fiap.oficina.application.ordemservico;

import br.com.fiap.oficina.domain.Pagina;
import br.com.fiap.oficina.domain.ordemservico.CadastroDeClientes;
import br.com.fiap.oficina.domain.ordemservico.OrdemServicoRepository;

// titular sem OS recebe página vazia, igual a CPF/CNPJ sem cadastro, para não revelar quem é cliente
public class ListarOrdensDoCliente {

    private final OrdemServicoRepository ordens;
    private final CadastroDeClientes clientes;

    public ListarOrdensDoCliente(OrdemServicoRepository ordens, CadastroDeClientes clientes) {
        this.ordens = ordens;
        this.clientes = clientes;
    }

    public Pagina<OrdemServicoResumoDTO> executar(String cpfCnpj, int pagina, int tamanho) {
        return ordens.listarPorCpfCnpj(clientes.normalizarCpfCnpj(cpfCnpj), pagina, tamanho)
                .map(OrdemServicoResumoDTO::de);
    }
}
