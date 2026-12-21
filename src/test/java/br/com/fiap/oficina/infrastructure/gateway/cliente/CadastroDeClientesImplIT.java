package br.com.fiap.oficina.infrastructure.gateway.cliente;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.fiap.oficina.domain.DomainException;
import br.com.fiap.oficina.domain.ordemservico.CadastroDeClientes;
import br.com.fiap.oficina.domain.ordemservico.DadosDoCliente;
import br.com.fiap.oficina.domain.ordemservico.DadosDoVeiculo;
import br.com.fiap.oficina.domain.ordemservico.VeiculoIdentificado;
import br.com.fiap.oficina.infrastructure.TestcontainersConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
@Import(TestcontainersConfig.class)
class CadastroDeClientesImplIT {

    @Autowired
    CadastroDeClientes cadastro;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void prepararBanco() {
        jdbc.execute("truncate table ordem_servico, veiculo, cliente, servico, item_estoque restart identity cascade");
        jdbc.update("insert into cliente (nome, cpf_cnpj) values ('Maria', '52998224725')");
        jdbc.update("insert into cliente (nome, cpf_cnpj) values ('Joao', '11144477735')");
        jdbc.update("insert into veiculo (placa, marca, modelo, ano, cliente_id) values ('ABC1D23', 'Fiat', 'Uno', 2020, 1)");
    }

    private VeiculoIdentificado identificar(String cpfCnpj, String email, String placa) {
        return cadastro.identificarOuCadastrar(new DadosDoCliente("Maria", cpfCnpj, email),
                new DadosDoVeiculo(placa, "Fiat", "Uno", 2020));
    }

    @Test
    void identificaComCpfMascaradoEPlacaMinusculaEGravaEmail() {
        VeiculoIdentificado veiculo = identificar("529.982.247-25", "Maria@Oficina.com", "abc-1d23");

        assertThat(veiculo).isEqualTo(new VeiculoIdentificado(1L, "52998224725", "ABC1D23"));
        assertThat(jdbc.queryForObject("select email from cliente where cpf_cnpj = '52998224725'", String.class))
                .isEqualTo("maria@oficina.com");
    }

    @Test
    void cadastraClienteEVeiculoInexistentes() {
        VeiculoIdentificado veiculo = identificar("390.533.447-05", "ana@oficina.com", "BRA2E19");

        assertThat(veiculo.cpfCnpj()).isEqualTo("39053344705");
        assertThat(veiculo.placa()).isEqualTo("BRA2E19");
        assertThat(jdbc.queryForObject("select c.cpf_cnpj from veiculo v join cliente c on c.id = v.cliente_id "
                + "where v.id = ?", String.class, veiculo.veiculoId())).isEqualTo("39053344705");
    }

    @Test
    void dadosInvalidosLancamDomainException() {
        assertThatThrownBy(() -> identificar("123", "maria@oficina.com", "ABC1D23"))
                .isExactlyInstanceOf(DomainException.class).extracting("codigo").isEqualTo("CPF_CNPJ_INVALIDO");
        assertThatThrownBy(() -> identificar("52998224725", "maria@oficina.com", "XX"))
                .isExactlyInstanceOf(DomainException.class).extracting("codigo").isEqualTo("PLACA_INVALIDA");
        assertThatThrownBy(() -> identificar("52998224725", "invalido", "ABC1D23"))
                .isExactlyInstanceOf(DomainException.class).extracting("codigo").isEqualTo("EMAIL_INVALIDO");
        assertThat(jdbc.queryForObject("select email from cliente where cpf_cnpj = '52998224725'", String.class))
                .isNull();
    }

    @Test
    void veiculoDeOutroClienteLancaDomainException() {
        assertThatThrownBy(() -> identificar("11144477735", "joao@oficina.com", "ABC1D23"))
                .isExactlyInstanceOf(DomainException.class).extracting("codigo")
                .isEqualTo("VEICULO_DE_OUTRO_CLIENTE");
    }

    @Test
    void normalizaCpfMascaradoParaSoDigitos() {
        assertThat(cadastro.normalizarCpfCnpj("529.982.247-25")).isEqualTo("52998224725");
    }

    @Test
    void normalizarFormatoInvalidoLancaDomainException() {
        assertThatThrownBy(() -> cadastro.normalizarCpfCnpj("123")).isExactlyInstanceOf(DomainException.class)
                .extracting("codigo").isEqualTo("CPF_CNPJ_INVALIDO");
    }
}
