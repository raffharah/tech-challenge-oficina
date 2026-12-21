package br.com.fiap.oficina.application.cliente;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.fiap.oficina.domain.DomainException;
import br.com.fiap.oficina.domain.cliente.CpfCnpj;
import br.com.fiap.oficina.domain.cliente.Placa;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class IdentificarClienteEVeiculoTest {

    private static final String CPF = "52998224725";
    private static final String OUTRO_CPF = "11144477735";

    private final Clock clock = Clock.fixed(Instant.parse("2026-01-10T10:00:00Z"), ZoneOffset.UTC);
    private final ClienteRepositoryEmMemoria clientes = new ClienteRepositoryEmMemoria();
    private final VeiculoRepositoryEmMemoria veiculos = new VeiculoRepositoryEmMemoria();
    private final IdentificarClienteEVeiculo identificar = new IdentificarClienteEVeiculo(clientes, veiculos, clock);

    @Test
    void cadastraClienteEVeiculoQueAindaNaoExistem() {
        ClienteEVeiculoDTO dto = identificar.executar(
                dados("Maria", "529.982.247-25", "Maria@Oficina.com", "abc-1d23", "Fiat", "Uno", 2020));

        assertThat(dto.cliente().id()).isNotNull();
        assertThat(dto.cliente().nome()).isEqualTo("Maria");
        assertThat(dto.cliente().cpfCnpj()).isEqualTo(CPF);
        assertThat(dto.cliente().email()).isEqualTo("maria@oficina.com");
        assertThat(dto.veiculo().placa()).isEqualTo("ABC1D23");
        assertThat(dto.veiculo().clienteId()).isEqualTo(dto.cliente().id());
        assertThat(veiculos.buscarPorPlaca(new Placa("ABC1D23")).orElseThrow().getModelo()).isEqualTo("Uno");
    }

    @Test
    void usaCadastrosExistentesESoSubstituiOEmail() {
        ClienteDTO cliente = new CadastrarCliente(clientes).executar(new CadastrarClienteDTO("Maria", CPF));
        new CadastrarVeiculo(veiculos, clientes, clock)
                .executar(new CadastrarVeiculoDTO("ABC1D23", "Fiat", "Uno", 2020, cliente.id()));

        ClienteEVeiculoDTO dto = identificar.executar(
                dados("Outro Nome", CPF, "nova@oficina.com", "ABC1D23", "VW", "Gol", 2010));

        assertThat(dto.cliente().id()).isEqualTo(cliente.id());
        assertThat(dto.cliente().nome()).isEqualTo("Maria");
        assertThat(dto.cliente().email()).isEqualTo("nova@oficina.com");
        assertThat(dto.veiculo().marca()).isEqualTo("Fiat");
        assertThat(dto.veiculo().ano()).isEqualTo(2020);
        assertThat(clientes.listar(0, 10).itens()).hasSize(1);
        assertThat(veiculos.listar(0, 10).itens()).hasSize(1);
    }

    @Test
    void clienteExistenteGanhaVeiculoNovo() {
        ClienteDTO cliente = new CadastrarCliente(clientes).executar(new CadastrarClienteDTO("Maria", CPF));

        ClienteEVeiculoDTO dto = identificar.executar(
                dados("Maria", CPF, "maria@oficina.com", "BRA2E19", "VW", "Gol", 2019));

        assertThat(dto.veiculo().clienteId()).isEqualTo(cliente.id());
        assertThat(veiculos.listarPorCliente(cliente.id())).hasSize(1);
    }

    @Test
    void placaDeOutroClienteLancaDomainExceptionSemGravar() {
        ClienteDTO dono = new CadastrarCliente(clientes).executar(new CadastrarClienteDTO("Joao", OUTRO_CPF));
        new CadastrarVeiculo(veiculos, clientes, clock)
                .executar(new CadastrarVeiculoDTO("ABC1D23", "Fiat", "Uno", 2020, dono.id()));

        assertThatThrownBy(() -> identificar.executar(
                dados("Maria", CPF, "maria@oficina.com", "ABC1D23", "Fiat", "Uno", 2020)))
                .isInstanceOfSatisfying(DomainException.class,
                        e -> assertThat(e.getCodigo()).isEqualTo("VEICULO_DE_OUTRO_CLIENTE"));
        assertThat(clientes.buscarPorCpfCnpj(new CpfCnpj(CPF))).isEmpty();
    }

    @Test
    void dadosInvalidosLancamDomainExceptionSemGravarNada() {
        assertInvalido(dados("Maria", "123", "maria@oficina.com", "ABC1D23", "Fiat", "Uno", 2020),
                "CPF_CNPJ_INVALIDO");
        assertInvalido(dados("Maria", CPF, "invalido", "ABC1D23", "Fiat", "Uno", 2020), "EMAIL_INVALIDO");
        assertInvalido(dados("Maria", CPF, "maria@oficina.com", "XX", "Fiat", "Uno", 2020), "PLACA_INVALIDA");
        assertInvalido(dados(" ", CPF, "maria@oficina.com", "ABC1D23", "Fiat", "Uno", 2020), "NOME_OBRIGATORIO");
        assertInvalido(dados("Maria", CPF, "maria@oficina.com", "ABC1D23", " ", "Uno", 2020), "VEICULO_INVALIDO");
        assertInvalido(dados("Maria", CPF, "maria@oficina.com", "ABC1D23", "Fiat", "Uno", 1800),
                "ANO_VEICULO_INVALIDO");
    }

    private void assertInvalido(IdentificarClienteEVeiculoDTO dados, String codigo) {
        assertThatThrownBy(() -> identificar.executar(dados))
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.getCodigo()).isEqualTo(codigo));
        assertThat(clientes.listar(0, 10).itens()).isEmpty();
        assertThat(veiculos.listar(0, 10).itens()).isEmpty();
    }

    private static IdentificarClienteEVeiculoDTO dados(String nome, String cpfCnpj, String email, String placa,
            String marca, String modelo, int ano) {
        return new IdentificarClienteEVeiculoDTO(nome, cpfCnpj, email, placa, marca, modelo, ano);
    }
}
