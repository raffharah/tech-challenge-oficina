package br.com.fiap.oficina.infrastructure.http.ordemservico;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record AbrirOrdemServicoRequest(
        @Schema(description = "Dados do cliente; cadastrado na abertura se o CPF/CNPJ ainda não existir.",
                example = "{\"nome\": \"Carlos Andrade\", \"cpfCnpj\": \"529.982.247-25\", "
                        + "\"email\": \"carlos.andrade@email.com\"}")
        @NotNull @Valid ClienteRequest cliente,
        @Schema(description = "Dados do veículo; cadastrado na abertura se a placa ainda não existir.",
                example = "{\"placa\": \"BRA2E19\", \"marca\": \"Volkswagen\", \"modelo\": \"Gol 1.0\", "
                        + "\"ano\": 2019}")
        @NotNull @Valid VeiculoRequest veiculo,
        @Schema(description = "Ids dos serviços solicitados; ao menos um.", example = "[1]")
        @NotEmpty List<@NotNull Long> servicos,
        @Schema(description = "Peças e insumos solicitados; ao menos um. Item repetido soma a quantidade.",
                example = "[{\"itemId\": 1, \"quantidade\": 2}]")
        @NotEmpty List<@NotNull @Valid ItemSolicitadoRequest> itens) {

    public record ClienteRequest(
            @Schema(description = "Nome do cliente; usado só no cadastro de cliente novo.", example = "Carlos Andrade")
            @NotBlank String nome,
            @Schema(description = "CPF ou CNPJ, com ou sem máscara.", example = "529.982.247-25")
            @NotBlank String cpfCnpj,
            @Schema(description = "E-mail para as notificações de status; grava ou substitui o cadastrado.",
                    example = "carlos.andrade@email.com")
            @NotBlank String email) {
    }

    public record VeiculoRequest(
            @Schema(description = "Placa, padrão antigo ou Mercosul, com ou sem hífen.", example = "BRA2E19")
            @NotBlank String placa,
            @Schema(description = "Marca; usada só no cadastro de veículo novo.", example = "Volkswagen")
            @NotBlank String marca,
            @Schema(description = "Modelo; usado só no cadastro de veículo novo.", example = "Gol 1.0")
            @NotBlank String modelo,
            @Schema(description = "Ano de fabricação; usado só no cadastro de veículo novo.", example = "2019")
            @NotNull Integer ano) {
    }

    public record ItemSolicitadoRequest(
            @Schema(description = "Id do item de estoque.", example = "1") @NotNull Long itemId,
            @Schema(description = "Quantidade solicitada, maior que zero.", example = "2") @NotNull Integer quantidade) {
    }
}
