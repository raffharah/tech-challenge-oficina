package br.com.fiap.oficina.application.ordemservico;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.fiap.oficina.domain.ordemservico.OrdemServico;
import br.com.fiap.oficina.domain.ordemservico.StatusOrdemServico;
import br.com.fiap.oficina.domain.ordemservico.VeiculoIdentificado;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class RegistroDeMudancaDeStatusTest {

    private final OrdemServicoRepositoryEmMemoria ordens = new OrdemServicoRepositoryEmMemoria();
    private final NotificacaoDeStatusEmMemoria notificacao = new NotificacaoDeStatusEmMemoria();
    private final RegistroDeMudancaDeStatus registro = new RegistroDeMudancaDeStatus(ordens, notificacao);

    @Test
    void gravaNotificaAOrdemGravadaEDevolveODto() {
        OrdemServico ordem = OrdemServico.abrir(new VeiculoIdentificado(7L, "52998224725", "ABC1D23"), List.of(),
                List.of(), Instant.parse("2026-01-10T10:00:00Z"));

        OrdemServicoDTO dto = registro.registrar(ordem);

        assertThat(dto.id()).isNotNull();
        assertThat(dto.status()).isEqualTo(StatusOrdemServico.RECEBIDA);
        assertThat(ordens.buscarPorId(dto.id())).isPresent();
        assertThat(notificacao.notificadas).extracting(OrdemServico::getId).containsExactly(dto.id());
    }
}
