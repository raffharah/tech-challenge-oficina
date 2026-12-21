package br.com.fiap.oficina.application.ordemservico;

import br.com.fiap.oficina.domain.ordemservico.CadastroDeClientes;
import br.com.fiap.oficina.domain.ordemservico.DadosDoCliente;
import br.com.fiap.oficina.domain.ordemservico.DadosDoVeiculo;
import br.com.fiap.oficina.domain.ordemservico.VeiculoIdentificado;

final class CadastroDeClientesSoNormaliza implements CadastroDeClientes {

    @Override
    public VeiculoIdentificado identificarOuCadastrar(DadosDoCliente cliente, DadosDoVeiculo veiculo) {
        throw new UnsupportedOperationException();
    }

    @Override
    public String normalizarCpfCnpj(String cpfCnpj) {
        return cpfCnpj.replaceAll("\\D", "");
    }
}
