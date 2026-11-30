package br.com.fiap.oficina.infrastructure.config;

import br.com.fiap.oficina.application.ordemservico.AbrirOrdemServico;
import br.com.fiap.oficina.application.ordemservico.AprovarOrcamento;
import br.com.fiap.oficina.application.ordemservico.AtualizarServico;
import br.com.fiap.oficina.application.ordemservico.CadastrarServico;
import br.com.fiap.oficina.application.ordemservico.CalcularTempoMedioExecucao;
import br.com.fiap.oficina.application.ordemservico.ConcluirDiagnostico;
import br.com.fiap.oficina.application.ordemservico.ConsultarAndamento;
import br.com.fiap.oficina.application.ordemservico.ConsultarServicos;
import br.com.fiap.oficina.application.ordemservico.DetalharOrdemServico;
import br.com.fiap.oficina.application.ordemservico.EntregarVeiculo;
import br.com.fiap.oficina.application.ordemservico.FinalizarOrdemServico;
import br.com.fiap.oficina.application.ordemservico.IncluirItemNaOrdem;
import br.com.fiap.oficina.application.ordemservico.IniciarDiagnostico;
import br.com.fiap.oficina.application.ordemservico.IncluirServicoNaOrdem;
import br.com.fiap.oficina.application.ordemservico.ListarOrdensDoCliente;
import br.com.fiap.oficina.application.ordemservico.ListarOrdensServico;
import br.com.fiap.oficina.application.ordemservico.RejeitarOrcamento;
import br.com.fiap.oficina.application.ordemservico.RemoverItemDaOrdem;
import br.com.fiap.oficina.application.ordemservico.RemoverServicoDaOrdem;
import br.com.fiap.oficina.application.ordemservico.RemoverServico;
import br.com.fiap.oficina.domain.ordemservico.CadastroDeClientes;
import br.com.fiap.oficina.domain.ordemservico.EstoqueDeItens;
import br.com.fiap.oficina.domain.ordemservico.NotificacaoDeStatus;
import br.com.fiap.oficina.domain.ordemservico.OrdemServicoRepository;
import br.com.fiap.oficina.domain.ordemservico.ServicoRepository;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Casos de uso do contexto Gestão de Ordens de Serviço
@Configuration
public class OrdemServicoBeanConfig {

    @Bean
    CadastrarServico cadastrarServico(ServicoRepository servicos) {
        return new CadastrarServico(servicos);
    }

    @Bean
    AtualizarServico atualizarServico(ServicoRepository servicos) {
        return new AtualizarServico(servicos);
    }

    @Bean
    ConsultarServicos consultarServicos(ServicoRepository servicos) {
        return new ConsultarServicos(servicos);
    }

    @Bean
    RemoverServico removerServico(ServicoRepository servicos) {
        return new RemoverServico(servicos);
    }

    @Bean
    AbrirOrdemServico abrirOrdemServico(OrdemServicoRepository ordens, CadastroDeClientes clientes,
            ServicoRepository servicos, EstoqueDeItens estoque, NotificacaoDeStatus notificacao,
            Clock clock) {
        return new AbrirOrdemServico(ordens, clientes, servicos, estoque, notificacao, clock);
    }

    @Bean
    IncluirServicoNaOrdem incluirServicoNaOrdem(OrdemServicoRepository ordens, ServicoRepository servicos) {
        return new IncluirServicoNaOrdem(ordens, servicos);
    }

    @Bean
    RemoverServicoDaOrdem removerServicoDaOrdem(OrdemServicoRepository ordens) {
        return new RemoverServicoDaOrdem(ordens);
    }

    @Bean
    IncluirItemNaOrdem incluirItemNaOrdem(OrdemServicoRepository ordens, EstoqueDeItens estoque) {
        return new IncluirItemNaOrdem(ordens, estoque);
    }

    @Bean
    RemoverItemDaOrdem removerItemDaOrdem(OrdemServicoRepository ordens) {
        return new RemoverItemDaOrdem(ordens);
    }

    @Bean
    ConcluirDiagnostico concluirDiagnostico(OrdemServicoRepository ordens, NotificacaoDeStatus notificacao,
            Clock clock) {
        return new ConcluirDiagnostico(ordens, notificacao, clock);
    }

    @Bean
    AprovarOrcamento aprovarOrcamento(OrdemServicoRepository ordens, CadastroDeClientes clientes,
            EstoqueDeItens estoque, NotificacaoDeStatus notificacao, Clock clock) {
        return new AprovarOrcamento(ordens, clientes, estoque, notificacao, clock);
    }

    @Bean
    RejeitarOrcamento rejeitarOrcamento(OrdemServicoRepository ordens, CadastroDeClientes clientes,
            NotificacaoDeStatus notificacao, Clock clock) {
        return new RejeitarOrcamento(ordens, clientes, notificacao, clock);
    }

    @Bean
    IniciarDiagnostico iniciarDiagnostico(OrdemServicoRepository ordens, NotificacaoDeStatus notificacao,
            Clock clock) {
        return new IniciarDiagnostico(ordens, notificacao, clock);
    }

    @Bean
    FinalizarOrdemServico finalizarOrdemServico(OrdemServicoRepository ordens, NotificacaoDeStatus notificacao,
            Clock clock) {
        return new FinalizarOrdemServico(ordens, notificacao, clock);
    }

    @Bean
    EntregarVeiculo entregarVeiculo(OrdemServicoRepository ordens, NotificacaoDeStatus notificacao,
            Clock clock) {
        return new EntregarVeiculo(ordens, notificacao, clock);
    }

    @Bean
    ConsultarAndamento consultarAndamento(OrdemServicoRepository ordens, CadastroDeClientes clientes) {
        return new ConsultarAndamento(ordens, clientes);
    }

    @Bean
    ListarOrdensDoCliente listarOrdensDoCliente(OrdemServicoRepository ordens, CadastroDeClientes clientes) {
        return new ListarOrdensDoCliente(ordens, clientes);
    }

    @Bean
    ListarOrdensServico listarOrdensServico(OrdemServicoRepository ordens) {
        return new ListarOrdensServico(ordens);
    }

    @Bean
    DetalharOrdemServico detalharOrdemServico(OrdemServicoRepository ordens) {
        return new DetalharOrdemServico(ordens);
    }

    @Bean
    CalcularTempoMedioExecucao calcularTempoMedioExecucao(OrdemServicoRepository ordens) {
        return new CalcularTempoMedioExecucao(ordens);
    }
}
