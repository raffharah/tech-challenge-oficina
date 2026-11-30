package br.com.fiap.oficina.infrastructure.db.ordemservico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.fiap.oficina.domain.ordemservico.ItemCotado;
import br.com.fiap.oficina.domain.ordemservico.OrdemServico;
import br.com.fiap.oficina.domain.ordemservico.OrdemServicoRepository;
import br.com.fiap.oficina.domain.ordemservico.Servico;
import br.com.fiap.oficina.domain.ordemservico.StatusOrdemServico;
import br.com.fiap.oficina.domain.ordemservico.TempoMedioDeExecucao;
import br.com.fiap.oficina.domain.ordemservico.VeiculoIdentificado;
import br.com.fiap.oficina.infrastructure.TestcontainersConfig;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
@Import(TestcontainersConfig.class)
class OrdemServicoRepositoryImplIT {

    private static final Instant ABERTURA = Instant.parse("2026-01-10T10:00:00Z");
    private static final Instant CONCLUSAO = Instant.parse("2026-01-10T12:00:00Z");

    @Autowired
    OrdemServicoRepository ordens;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void prepararBanco() {
        jdbc.execute("truncate table ordem_servico, veiculo, cliente, servico, item_estoque restart identity cascade");
        jdbc.update("insert into cliente (nome, cpf_cnpj) values ('Maria', '52998224725')");
        jdbc.update("insert into veiculo (placa, marca, modelo, ano, cliente_id) values ('ABC1D23', 'Fiat', 'Uno', 2020, 1)");
        jdbc.update("insert into servico (nome, valor_padrao) values ('Troca de oleo', 100.00)");
        jdbc.update("insert into item_estoque (sku, nome, tipo, preco_venda, saldo_fisico) values ('OLE-1', 'Oleo', 'INSUMO', 35.50, 10)");
    }

    private OrdemServico ordemCompleta() {
        OrdemServico ordem = OrdemServico.abrir(new VeiculoIdentificado(1L, "52998224725", "ABC1D23"), List.of(), List.of(), ABERTURA);
        ordem.iniciarDiagnostico(ABERTURA);
        ordem.incluirServico(new Servico(1L, "Troca de oleo", new BigDecimal("100.00")));
        ordem.incluirItem(new ItemCotado(1L, "OLE-1", "Oleo", new BigDecimal("35.50")), 2);
        ordem.concluirDiagnostico(CONCLUSAO);
        return ordem;
    }

    @Test
    void salvaERecarregaComComponentesTotalEHistoricoEmOrdem() {
        OrdemServico salva = ordens.salvar(ordemCompleta());

        OrdemServico lida = ordens.buscarPorId(salva.getId()).orElseThrow();

        assertThat(lida.getVeiculoId()).isEqualTo(1L);
        assertThat(lida.getCpfCnpj()).isEqualTo("52998224725");
        assertThat(lida.getPlaca()).isEqualTo("ABC1D23");
        assertThat(lida.getStatus()).isEqualTo(StatusOrdemServico.AGUARDANDO_APROVACAO);
        assertThat(lida.getTotal()).isEqualByComparingTo("171.00");
        assertThat(lida.getServicos()).singleElement().satisfies(s -> {
            assertThat(s.servicoId()).isEqualTo(1L);
            assertThat(s.nome()).isEqualTo("Troca de oleo");
            assertThat(s.valor()).isEqualByComparingTo("100.00");
        });
        assertThat(lida.getItens()).singleElement().satisfies(i -> {
            assertThat(i.itemId()).isEqualTo(1L);
            assertThat(i.sku()).isEqualTo("OLE-1");
            assertThat(i.quantidade()).isEqualTo(2);
            assertThat(i.precoUnitario()).isEqualByComparingTo("35.50");
        });
        assertThat(lida.getHistorico()).extracting(m -> m.status()).containsExactly(
                StatusOrdemServico.RECEBIDA, StatusOrdemServico.EM_DIAGNOSTICO,
                StatusOrdemServico.AGUARDANDO_APROVACAO);
        assertThat(lida.getHistorico().get(2).dataHora()).isEqualTo(CONCLUSAO);
    }

    @Test
    void atualizaMantendoIdERemovendoComponente() {
        OrdemServico aberta = OrdemServico.abrir(new VeiculoIdentificado(1L, "52998224725", "ABC1D23"), List.of(), List.of(), ABERTURA);
        aberta.iniciarDiagnostico(ABERTURA);
        OrdemServico salva = ordens.salvar(aberta);
        salva.incluirItem(new ItemCotado(1L, "OLE-1", "Oleo", new BigDecimal("35.50")), 2);
        ordens.salvar(salva);
        OrdemServico recarregada = ordens.buscarPorId(salva.getId()).orElseThrow();
        recarregada.removerItem(1L);

        ordens.salvar(recarregada);

        OrdemServico lida = ordens.buscarPorId(salva.getId()).orElseThrow();
        assertThat(lida.getId()).isEqualTo(salva.getId());
        assertThat(lida.getItens()).isEmpty();
        assertThat(lida.getHistorico()).hasSize(2);
    }

    @Test
    void removerVeiculoServicoOuItemReferenciadoViolaIntegridade() {
        ordens.salvar(ordemCompleta());

        assertThatThrownBy(() -> jdbc.update("delete from veiculo where id = 1"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("delete from servico where id = 1"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("delete from item_estoque where id = 1"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void listaPorPrioridadeDeStatusSemFinalizadasEEntreguesPaginado() {
        VeiculoIdentificado veiculo = new VeiculoIdentificado(1L, "52998224725", "ABC1D23");
        Instant t = ABERTURA;
        OrdemServico recebida = ordens.salvar(OrdemServico.abrir(veiculo, List.of(), List.of(), t));
        OrdemServico recebidaNova = ordens.salvar(OrdemServico.abrir(veiculo, List.of(), List.of(), t.plusSeconds(60)));
        OrdemServico recebidaMesmaData = ordens.salvar(OrdemServico.abrir(veiculo, List.of(), List.of(), t.plusSeconds(60)));
        OrdemServico diagnostico = OrdemServico.abrir(veiculo, List.of(), List.of(), t.plusSeconds(10));
        diagnostico.iniciarDiagnostico(t.plusSeconds(20));
        diagnostico = ordens.salvar(diagnostico);
        OrdemServico aguardando = ordens.salvar(ordemCompleta());
        OrdemServico execucao = ordemCompleta();
        execucao.aprovar(CONCLUSAO.plusSeconds(60));
        execucao = ordens.salvar(execucao);
        OrdemServico finalizada = ordemCompleta();
        finalizada.aprovar(CONCLUSAO.plusSeconds(60));
        finalizada.finalizar(CONCLUSAO.plusSeconds(120));
        ordens.salvar(finalizada);
        OrdemServico entregue = ordemCompleta();
        entregue.aprovar(CONCLUSAO.plusSeconds(60));
        entregue.finalizar(CONCLUSAO.plusSeconds(120));
        entregue.entregar(CONCLUSAO.plusSeconds(180));
        ordens.salvar(entregue);
        OrdemServico cancelada = ordemCompleta();
        cancelada.rejeitar(CONCLUSAO.plusSeconds(60));
        cancelada = ordens.salvar(cancelada);
        assertThat(cancelada.getStatus()).isEqualTo(StatusOrdemServico.CANCELADA);

        var primeira = ordens.listarPorPrioridade(0, 4);
        var segunda = ordens.listarPorPrioridade(1, 4);

        assertThat(primeira.total()).isEqualTo(7);
        assertThat(primeira.itens()).extracting(OrdemServico::getId).containsExactly(
                execucao.getId(), aguardando.getId(), diagnostico.getId(), recebida.getId());
        assertThat(segunda.itens()).extracting(OrdemServico::getId).containsExactly(
                recebidaNova.getId(), recebidaMesmaData.getId(), cancelada.getId());
    }

    @Test
    void tempoMedioDeExecucaoConsideraSoAsOrdensFinalizadasEEntregues() {
        OrdemServico emExecucao = ordemCompleta();
        emExecucao.aprovar(CONCLUSAO.plusSeconds(60));
        OrdemServico finalizada = ordemCompleta();
        finalizada.aprovar(CONCLUSAO.plusSeconds(60));
        finalizada.finalizar(CONCLUSAO.plusSeconds(3660));
        OrdemServico entregue = ordemCompleta();
        entregue.aprovar(CONCLUSAO.plusSeconds(60));
        entregue.finalizar(CONCLUSAO.plusSeconds(7260));
        entregue.entregar(CONCLUSAO.plusSeconds(8000));
        ordens.salvar(ordemCompleta());
        ordens.salvar(emExecucao);
        ordens.salvar(finalizada);
        ordens.salvar(entregue);

        TempoMedioDeExecucao tempoMedio = ordens.tempoMedioDeExecucao();

        assertThat(tempoMedio.ordens()).isEqualTo(2);
        assertThat(tempoMedio.media()).isEqualTo(Duration.ofMinutes(90));
    }

    @Test
    void tempoMedioDeExecucaoSemOrdensFinalizadasNaoTemMedia() {
        OrdemServico emExecucao = ordemCompleta();
        emExecucao.aprovar(CONCLUSAO.plusSeconds(60));
        ordens.salvar(emExecucao);

        TempoMedioDeExecucao tempoMedio = ordens.tempoMedioDeExecucao();

        assertThat(tempoMedio.ordens()).isZero();
        assertThat(tempoMedio.media()).isNull();
    }

    @Test
    void listaPorCpfCnpjSoDoTitularPorAberturaDecrescente() {
        jdbc.update("insert into cliente (nome, cpf_cnpj) values ('Joao', '11144477735')");
        jdbc.update("insert into veiculo (placa, marca, modelo, ano, cliente_id) values ('XYZ9K88', 'VW', 'Gol', 2019, 2)");
        ordens.salvar(OrdemServico.abrir(new VeiculoIdentificado(1L, "52998224725", "ABC1D23"), List.of(), List.of(), ABERTURA));
        ordens.salvar(OrdemServico.abrir(new VeiculoIdentificado(2L, "11144477735", "XYZ9K88"), List.of(), List.of(), ABERTURA));
        ordens.salvar(OrdemServico.abrir(new VeiculoIdentificado(1L, "52998224725", "ABC1D23"), List.of(), List.of(), ABERTURA.plusSeconds(3600)));

        var pagina = ordens.listarPorCpfCnpj("52998224725", 0, 20);

        assertThat(pagina.total()).isEqualTo(2);
        assertThat(pagina.itens()).extracting(OrdemServico::getId).containsExactly(3L, 1L);
        assertThat(ordens.listarPorCpfCnpj("39053344705", 0, 20).itens()).isEmpty();
    }
}
