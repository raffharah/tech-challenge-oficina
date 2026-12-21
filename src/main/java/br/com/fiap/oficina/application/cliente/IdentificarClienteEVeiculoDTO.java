package br.com.fiap.oficina.application.cliente;

public record IdentificarClienteEVeiculoDTO(String nome, String cpfCnpj, String email, String placa, String marca,
        String modelo, int ano) {
}
