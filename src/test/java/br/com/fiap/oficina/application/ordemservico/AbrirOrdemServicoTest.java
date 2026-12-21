package br.com.fiap.oficina.application.ordemservico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.fiap.oficina.application.ordemservico.AbrirOrdemServicoDTO.ItemSolicitadoDTO;
import br.com.fiap.oficina.domain.DomainException;
import br.com.fiap.oficina.domain.NaoEncontradoException;
import br.com.fiap.oficina.domain.ordemservico.CadastroDeClientes;
import br.com.fiap.oficina.domain.ordemservico.DadosDoCliente;
import br.com.fiap.oficina.domain.ordemservico.DadosDoVeiculo;
import br.com.fiap.oficina.domain.ordemservico.ItemCotado;
import br.com.fiap.oficina.domain.ordemservico.Servico;
import br.com.fiap.oficina.domain.ordemservico.StatusOrdemServico;
import br.com.fiap.oficina.domain.ordemservico.VeiculoIdentificado;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import org.junit.jupiter.api.Test;

class AbrirOrdemServicoTest {

    private static final Instant AGORA = Instant.parse("2026-01-10T10:00:00Z");

    private final OrdemServicoRepositoryEmMemoria ordens = new OrdemServicoRepositoryEmMemoria();
    private final ServicoRepositoryEmMemoria servicos = new ServicoRepositoryEmMemoria();
    private final EstoqueDeItensEmMemoria estoque = new EstoqueDeItensEmMemoria(
            Map.of(10L, new ItemCotado(10L, "OLE-1", "Oleo 5W30", new BigDecimal("35.50"))));
    private final Clock clock = Clock.fixed(AGORA, ZoneOffset.UTC);
    private final NotificacaoDeStatusEmMemoria notificacao = new NotificacaoDeStatusEmMemoria();
    private final List<String> identificados = new ArrayList<>();

    @Test
    void abreOrdemRecebidaComServicosEItens() {
        Long servicoId = servicos.salvar(new Servico(null, "Troca de oleo", new BigDecimal("100.00"))).getId();
        AbrirOrdemServico abrir = abrir((cliente, veiculo) -> new VeiculoIdentificado(7L, "52998224725", "ABC1D23"));

        OrdemServicoDTO dto = abrir.executar(dto("529.982.247-25", "abc-1d23", List.of(servicoId), 10L));

        assertThat(dto.id()).isEqualTo(1L);
        assertThat(dto.status()).isEqualTo(StatusOrdemServico.RECEBIDA);
        assertThat(dto.cpfCnpj()).isEqualTo("52998224725");
        assertThat(dto.placa()).isEqualTo("ABC1D23");
        assertThat(dto.servicos()).extracting(OrdemServicoDTO.ServicoDaOrdemDTO::nome).containsExactly("Troca de oleo");
        assertThat(dto.itens()).extracting(OrdemServicoDTO.ItemDaOrdemDTO::quantidade).containsExactly(2);
        assertThat(dto.total()).isNull();
        assertThat(dto.historico()).extracting(OrdemServicoDTO.MudancaDeStatusDTO::dataHora).containsOnly(AGORA);
        assertThat(ordens.buscarPorId(1L).orElseThrow().getStatus()).isEqualTo(StatusOrdemServico.RECEBIDA);
        assertThat(estoque.baixas).isEmpty();
        assertThat(notificacao.notificadas).singleElement().satisfies(o -> {
            assertThat(o.getId()).isEqualTo(1L);
            assertThat(o.getStatus()).isEqualTo(StatusOrdemServico.RECEBIDA);
        });
    }

    @Test
    void repassaDadosDoClienteEDoVeiculoParaIdentificarOuCadastrar() {
        Long servicoId = servicos.salvar(new Servico(null, "Troca de oleo", new BigDecimal("100.00"))).getId();
        List<Object> recebidos = new ArrayList<>();

        abrir((cliente, veiculo) -> {
            recebidos.add(cliente);
            recebidos.add(veiculo);
            return new VeiculoIdentificado(7L, "52998224725", "ABC1D23");
        }).executar(dto("52998224725", "ABC1D23", List.of(servicoId), 10L));

        assertThat(recebidos).containsExactly(
                new DadosDoCliente("Maria", "52998224725", "maria@oficina.com"),
                new DadosDoVeiculo("ABC1D23", "Fiat", "Uno", 2020));
    }

    @Test
    void servicoInexistenteLancaNaoEncontradoSemSalvarNemCadastrar() {
        AbrirOrdemServico abrir = abrir((cliente, veiculo) -> new VeiculoIdentificado(7L, "52998224725", "ABC1D23"));

        assertThatThrownBy(() -> abrir.executar(dto("52998224725", "ABC1D23", List.of(99L), 10L)))
                .isInstanceOfSatisfying(NaoEncontradoException.class,
                        e -> assertThat(e.getCodigo()).isEqualTo("SERVICO_NAO_ENCONTRADO"));
        assertThat(ordens.quantidade()).isZero();
        assertThat(identificados).isEmpty();
        assertThat(notificacao.notificadas).isEmpty();
    }

    @Test
    void itemInexistenteLancaNaoEncontradoSemSalvarNemCadastrar() {
        Long servicoId = servicos.salvar(new Servico(null, "Troca de oleo", new BigDecimal("100.00"))).getId();
        AbrirOrdemServico abrir = abrir((cliente, veiculo) -> new VeiculoIdentificado(7L, "52998224725", "ABC1D23"));

        assertThatThrownBy(() -> abrir.executar(dto("52998224725", "ABC1D23", List.of(servicoId), 99L)))
                .isInstanceOfSatisfying(NaoEncontradoException.class,
                        e -> assertThat(e.getCodigo()).isEqualTo("ITEM_NAO_ENCONTRADO"));
        assertThat(ordens.quantidade()).isZero();
        assertThat(identificados).isEmpty();
    }

    @Test
    void dadosInvalidosOuDonoDiferenteLancamDomainExceptionSemSalvar() {
        AbrirOrdemServico abrir = abrir((cliente, veiculo) -> {
            throw new DomainException("CPF_CNPJ_INVALIDO", "CPF/CNPJ invalido");
        });

        Long servicoId = servicos.salvar(new Servico(null, "Troca de oleo", new BigDecimal("100.00"))).getId();

        assertThatThrownBy(() -> abrir.executar(dto("1", "X", List.of(servicoId), 10L)))
                .isInstanceOf(DomainException.class).hasMessage("CPF/CNPJ invalido");
        assertThat(ordens.quantidade()).isZero();
        assertThat(notificacao.notificadas).isEmpty();
    }

    private AbrirOrdemServicoDTO dto(String cpfCnpj, String placa, List<Long> servicoIds, Long itemId) {
        return new AbrirOrdemServicoDTO(new DadosDoCliente("Maria", cpfCnpj, "maria@oficina.com"),
                new DadosDoVeiculo(placa, "Fiat", "Uno", 2020), servicoIds, List.of(new ItemSolicitadoDTO(itemId, 2)));
    }

    private AbrirOrdemServico abrir(BiFunction<DadosDoCliente, DadosDoVeiculo, VeiculoIdentificado> identificar) {
        return new AbrirOrdemServico(ordens, new CadastroDeClientes() {
            @Override
            public VeiculoIdentificado identificarOuCadastrar(DadosDoCliente cliente, DadosDoVeiculo veiculo) {
                identificados.add(cliente.cpfCnpj());
                return identificar.apply(cliente, veiculo);
            }

            @Override
            public String normalizarCpfCnpj(String cpfCnpj) {
                return cpfCnpj;
            }
        }, servicos, estoque, notificacao, clock);
    }
}
