package br.com.fiap.oficina.application.cliente;

import br.com.fiap.oficina.domain.DomainException;
import br.com.fiap.oficina.domain.cliente.Cliente;
import br.com.fiap.oficina.domain.cliente.ClienteRepository;
import br.com.fiap.oficina.domain.cliente.CpfCnpj;
import br.com.fiap.oficina.domain.cliente.Email;
import br.com.fiap.oficina.domain.cliente.Placa;
import br.com.fiap.oficina.domain.cliente.Veiculo;
import br.com.fiap.oficina.domain.cliente.VeiculoRepository;
import java.time.Clock;
import java.time.Year;
import java.util.Optional;

// Identificação do cliente e do veículo na abertura da OS: usa o cadastro existente (só o e-mail é
// substituído) e cadastra o que ainda não existe. Valida tudo antes de gravar qualquer coisa.
public class IdentificarClienteEVeiculo {

    private final ClienteRepository clientes;
    private final VeiculoRepository veiculos;
    private final Clock clock;

    public IdentificarClienteEVeiculo(ClienteRepository clientes, VeiculoRepository veiculos, Clock clock) {
        this.clientes = clientes;
        this.veiculos = veiculos;
        this.clock = clock;
    }

    public ClienteEVeiculoDTO executar(IdentificarClienteEVeiculoDTO dto) {
        CpfCnpj cpfCnpj = new CpfCnpj(dto.cpfCnpj());
        Email email = new Email(dto.email());
        Placa placa = new Placa(dto.placa());
        Cliente cliente = clientes.buscarPorCpfCnpj(cpfCnpj)
                .orElseGet(() -> new Cliente(null, dto.nome(), cpfCnpj, null));
        Optional<Veiculo> veiculoCadastrado = veiculos.buscarPorPlaca(placa);
        if (veiculoCadastrado.isPresent() && !veiculoCadastrado.get().getClienteId().equals(cliente.getId())) {
            throw new DomainException("VEICULO_DE_OUTRO_CLIENTE", "Veiculo pertence a outro cliente");
        }
        if (veiculoCadastrado.isEmpty()) {
            novoVeiculo(dto, placa, null);
        }

        cliente.registrarEmail(email);
        Cliente salvo = clientes.salvar(cliente);
        Veiculo veiculo = veiculoCadastrado.orElseGet(() -> veiculos.salvar(novoVeiculo(dto, placa, salvo.getId())));
        return new ClienteEVeiculoDTO(ClienteDTO.de(salvo), VeiculoDTO.de(veiculo));
    }

    private Veiculo novoVeiculo(IdentificarClienteEVeiculoDTO dto, Placa placa, Long clienteId) {
        return new Veiculo(null, placa, dto.marca(), dto.modelo(), dto.ano(), clienteId, Year.now(clock).getValue());
    }
}
