package br.com.fiap.oficina.infrastructure.gateway.cliente;

import br.com.fiap.oficina.application.cliente.ClienteEVeiculoDTO;
import br.com.fiap.oficina.application.cliente.IdentificarClienteEVeiculo;
import br.com.fiap.oficina.application.cliente.IdentificarClienteEVeiculoDTO;
import br.com.fiap.oficina.domain.cliente.CpfCnpj;
import br.com.fiap.oficina.domain.ordemservico.CadastroDeClientes;
import br.com.fiap.oficina.domain.ordemservico.DadosDoCliente;
import br.com.fiap.oficina.domain.ordemservico.DadosDoVeiculo;
import br.com.fiap.oficina.domain.ordemservico.VeiculoIdentificado;
import org.springframework.stereotype.Component;

@Component
public class CadastroDeClientesImpl implements CadastroDeClientes {

    private final IdentificarClienteEVeiculo identificar;

    CadastroDeClientesImpl(IdentificarClienteEVeiculo identificar) {
        this.identificar = identificar;
    }

    @Override
    public VeiculoIdentificado identificarOuCadastrar(DadosDoCliente cliente, DadosDoVeiculo veiculo) {
        ClienteEVeiculoDTO identificados = identificar.executar(new IdentificarClienteEVeiculoDTO(cliente.nome(),
                cliente.cpfCnpj(), cliente.email(), veiculo.placa(), veiculo.marca(), veiculo.modelo(), veiculo.ano()));
        return new VeiculoIdentificado(identificados.veiculo().id(), identificados.cliente().cpfCnpj(),
                identificados.veiculo().placa());
    }

    @Override
    public String normalizarCpfCnpj(String cpfCnpj) {
        return new CpfCnpj(cpfCnpj).valor();
    }
}
