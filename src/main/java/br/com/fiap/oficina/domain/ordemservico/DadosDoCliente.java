package br.com.fiap.oficina.domain.ordemservico;

// Dados do cliente informados na abertura da OS; a validação fica com o contexto cliente
public record DadosDoCliente(String nome, String cpfCnpj, String email) {
}
