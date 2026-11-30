package br.com.fiap.oficina.infrastructure.db.ordemservico;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface OrdemServicoJpaRepository extends JpaRepository<OrdemServicoEntity, Long> {

    Page<OrdemServicoEntity> findByCpfCnpj(String cpfCnpj, Pageable pageable);

    @Query(value = """
            select o from OrdemServicoEntity o
            where o.status not in (br.com.fiap.oficina.domain.ordemservico.StatusOrdemServico.FINALIZADA,
                                   br.com.fiap.oficina.domain.ordemservico.StatusOrdemServico.ENTREGUE)
            order by case o.status
                when br.com.fiap.oficina.domain.ordemservico.StatusOrdemServico.EM_EXECUCAO then 0
                when br.com.fiap.oficina.domain.ordemservico.StatusOrdemServico.AGUARDANDO_APROVACAO then 1
                when br.com.fiap.oficina.domain.ordemservico.StatusOrdemServico.EM_DIAGNOSTICO then 2
                when br.com.fiap.oficina.domain.ordemservico.StatusOrdemServico.RECEBIDA then 3
                else 4 end, o.abertaEm, o.id""",
            countQuery = """
            select count(o) from OrdemServicoEntity o
            where o.status not in (br.com.fiap.oficina.domain.ordemservico.StatusOrdemServico.FINALIZADA,
                                   br.com.fiap.oficina.domain.ordemservico.StatusOrdemServico.ENTREGUE)""")
    Page<OrdemServicoEntity> listarPorPrioridade(Pageable pageable);

    // AD-005: da primeira entrada em EM_EXECUCAO até a primeira em FINALIZADA, lidas do histórico
    @Query(nativeQuery = true, value = """
            select avg(extract(epoch from (fim.data_hora - inicio.data_hora)) * 1000) as media,
                   count(*) as ordens
            from (select ordem_servico_id, min(data_hora) as data_hora from ordem_servico_historico
                  where status = 'EM_EXECUCAO' group by ordem_servico_id) inicio
            join (select ordem_servico_id, min(data_hora) as data_hora from ordem_servico_historico
                  where status = 'FINALIZADA' group by ordem_servico_id) fim
              on fim.ordem_servico_id = inicio.ordem_servico_id""")
    TempoMedioLido tempoMedioDeExecucao();

    interface TempoMedioLido {

        Double getMedia();

        Long getOrdens();
    }
}
