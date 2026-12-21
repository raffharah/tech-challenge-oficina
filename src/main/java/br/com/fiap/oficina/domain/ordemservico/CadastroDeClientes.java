package br.com.fiap.oficina.domain.ordemservico;

public interface CadastroDeClientes {

    // Localiza cliente e veículo pelo CPF/CNPJ e pela placa, cadastrando o que não existir, e grava o e-mail
    VeiculoIdentificado identificarOuCadastrar(DadosDoCliente cliente, DadosDoVeiculo veiculo);

    String normalizarCpfCnpj(String cpfCnpj);
}
