package br.com.fiap.oficina.application.ordemservico;

import br.com.fiap.oficina.domain.ordemservico.OrdemServico;
import br.com.fiap.oficina.domain.ordemservico.OrdemServicoRepository;
import br.com.fiap.oficina.domain.ordemservico.StatusOrdemServico;
import br.com.fiap.oficina.domain.ordemservico.TempoMedioDeExecucao;
import br.com.fiap.oficina.domain.Pagina;
import java.time.Duration;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

class OrdemServicoRepositoryEmMemoria implements OrdemServicoRepository {

    private final Map<Long, OrdemServico> armazenadas = new LinkedHashMap<>();
    private long sequencia = 0;

    @Override
    public OrdemServico salvar(OrdemServico ordem) {
        Long id = ordem.getId() == null ? ++sequencia : ordem.getId();
        armazenadas.put(id, copia(id, ordem));
        return copia(id, ordem);
    }

    @Override
    public Optional<OrdemServico> buscarPorId(Long id) {
        return Optional.ofNullable(armazenadas.get(id)).map(o -> copia(id, o));
    }

    @Override
    public Pagina<OrdemServico> listarPorPrioridade(int pagina, int tamanho) {
        List<StatusOrdemServico> prioridade = List.of(StatusOrdemServico.EM_EXECUCAO,
                StatusOrdemServico.AGUARDANDO_APROVACAO, StatusOrdemServico.EM_DIAGNOSTICO,
                StatusOrdemServico.RECEBIDA, StatusOrdemServico.CANCELADA);
        return Pagina.de(armazenadas.keySet().stream().map(id -> copia(id, armazenadas.get(id)))
                .filter(o -> prioridade.contains(o.getStatus()))
                .sorted(Comparator.comparing((OrdemServico o) -> prioridade.indexOf(o.getStatus()))
                        .thenComparing(OrdemServico::getAbertaEm).thenComparing(OrdemServico::getId))
                .toList(), pagina, tamanho);
    }

    @Override
    public Pagina<OrdemServico> listarPorCpfCnpj(String cpfCnpj, int pagina, int tamanho) {
        return Pagina.de(maisNovasPrimeiro().filter(o -> o.getCpfCnpj().equals(cpfCnpj)).toList(), pagina,
                tamanho);
    }

    private Stream<OrdemServico> maisNovasPrimeiro() {
        return armazenadas.keySet().stream().map(id -> copia(id, armazenadas.get(id)))
                .sorted(Comparator.comparing(OrdemServico::getAbertaEm).reversed()
                        .thenComparing(OrdemServico::getId, Comparator.reverseOrder()));
    }

    @Override
    public TempoMedioDeExecucao tempoMedioDeExecucao() {
        List<Duration> tempos = armazenadas.values().stream()
                .flatMap(o -> o.tempoDeExecucao().stream()).toList();
        if (tempos.isEmpty()) {
            return TempoMedioDeExecucao.semOrdens();
        }
        long totalMillis = tempos.stream().mapToLong(Duration::toMillis).sum();
        return new TempoMedioDeExecucao(Duration.ofMillis(totalMillis / tempos.size()), tempos.size());
    }

    private static OrdemServico copia(Long id, OrdemServico o) {
        return OrdemServico.restaurar(id, o.getVeiculoId(), o.getCpfCnpj(), o.getPlaca(), o.getStatus(), o.getTotal(),
                o.getServicos(), o.getItens(), o.getHistorico());
    }

    int quantidade() {
        return armazenadas.size();
    }
}
