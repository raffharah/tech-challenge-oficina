package br.com.fiap.oficina.domain.ordemservico;

// Dados do veículo informados na abertura da OS; a validação fica com o contexto cliente
public record DadosDoVeiculo(String placa, String marca, String modelo, int ano) {
}
