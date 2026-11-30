package br.com.fiap.oficina.application.ordemservico;

import br.com.fiap.oficina.domain.ordemservico.CadastroDeClientes;
import br.com.fiap.oficina.domain.ordemservico.VeiculoIdentificado;

final class CadastroDeClientesSoNormaliza implements CadastroDeClientes {

    @Override
    public VeiculoIdentificado identificar(String cpfCnpj, String placa) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void registrarEmail(String cpfCnpj, String email) {
        throw new UnsupportedOperationException();
    }

    @Override
    public String normalizarCpfCnpj(String cpfCnpj) {
        return cpfCnpj.replaceAll("\\D", "");
    }
}
