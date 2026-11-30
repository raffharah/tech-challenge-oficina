# Refatoração e Conteinerização Specification

## Problem Statement

A fase 2 pede refatorar o código da fase 1 com Clean Code e Clean Architecture e revisar a conteinerização (`docs/fase2-tech-challenge.md`, "Evolução da aplicação" e "Conteinerização"). O código já segue as camadas, mas acumulou nomes que não dizem o que fazem, repetição entre casos de uso e um contorno no repositório de veículos. O contêiner não tem verificação de saúde (achado `DS-0026` do Trivy), e a aplicação não expõe o estado de saúde que as probes do Kubernetes vão consultar.

## Goals

- [x] REF-01: a porta da OS para o contexto de clientes tem nome que diz o que ela faz.
- [x] REF-02: os casos de uso de mudança de status não repetem a gravação e a notificação.
- [x] REF-03: o veículo lido do banco não é revalidado contra o relógio.
- [x] REF-04: o tempo médio de execução é calculado no banco, sem carregar as OS finalizadas na memória.
- [x] REF-05: os beans ficam registrados por contexto, sem comentários de marcação soltos no código.
- [x] CNT-01: a aplicação expõe saúde, prontidão e vivacidade para o contêiner e o Kubernetes.
- [x] CNT-02: a imagem verifica a própria saúde e a JVM respeita o limite de memória do contêiner.
- [x] CNT-03: a aplicação termina as requisições em andamento antes de desligar.
- [x] CNT-04: o `docker-compose` só considera a aplicação pronta quando ela responde saudável.

## Out of Scope

| Feature | Reason |
| --- | --- |
| Publicar a imagem em registry | Entra com o deploy no cluster (pipeline) |
| Manifestos Kubernetes e Terraform | Escopos próprios da fase 2 |
| Mudança de contrato da API | Refatoração não muda rota, corpo nem código de erro |
| Métricas (Prometheus) | O HPA usa CPU e memória do metrics-server; sem requisito de métrica da aplicação |

---

## Assumptions & Open Questions

| Assumption / decision | Chosen default | Rationale | Confirmed? |
| --- | --- | --- | --- |
| Nome da porta | `CadastroDeVeiculos` vira `CadastroDeClientes` | Ela identifica o cliente e o veículo dele, normaliza o CPF/CNPJ e registra o e-mail do cliente | y |
| Gravação e notificação | Classe interna `RegistroDeMudancaDeStatus` em `application/ordemservico`, no padrão de `OrdensDoTitular` | Um ponto só para salvar, notificar e converter em DTO | y |
| Veículo lido do banco | `Veiculo.restaurar(...)` sem validação, como `OrdemServico.restaurar` | O dado já foi validado na gravação; o ano máximo muda com o tempo | y |
| Tempo médio no banco | Porta nova `OrdemServicoRepository.tempoMedioDeExecucao()` com SQL que agrega o histórico | Mesma regra do AD-005: primeira entrada em `EM_EXECUCAO` até a primeira em `FINALIZADA` | y |
| Saúde | Spring Boot Actuator, só `health` exposto e público; grupos `liveness` e `readiness` | Probes do Kubernetes e `HEALTHCHECK` sem expor detalhes | y |
| Memória da JVM | `-XX:MaxRAMPercentage=75` na imagem | Sem isso a JVM ignora o limite do pod e o HPA por memória fica sem sentido | y |

**Open questions:** none.

---

## User Stories

### P1: Código mais claro sem mudar o comportamento ⭐ MVP

**User Story**: Como desenvolvedor do grupo, quero nomes e responsabilidades claros para evoluir o código sem retrabalho.

**Acceptance Criteria**:

1. The sistema SHALL manter rotas, corpos e códigos de erro da API iguais aos da `main` antes da refatoração.
2. WHEN um caso de uso muda o status da OS THEN o sistema SHALL gravar, notificar e devolver a OS por um único colaborador.
3. WHEN o repositório lê um veículo THEN o sistema SHALL reconstruí-lo sem validar o ano contra a data atual.
4. WHEN o funcionário consulta o tempo médio THEN o sistema SHALL calcular média e quantidade numa consulta ao banco, com a regra do AD-005.
5. IF nenhuma OS foi finalizada THEN o sistema SHALL responder média nula e quantidade zero, como hoje.

### P1: Contêiner pronto para orquestração ⭐ MVP

**User Story**: Como responsável pelo deploy, quero que o contêiner diga se está saudável para o Kubernetes reiniciar ou tirar de rotação quem não está.

**Acceptance Criteria**:

1. WHEN alguém chama `GET /actuator/health` (e `/liveness`, `/readiness`) sem token THEN o sistema SHALL responder 200 com `UP` enquanto a aplicação e o banco respondem.
2. The sistema SHALL não expor outros endpoints do Actuator.
3. The imagem SHALL declarar `HEALTHCHECK` contra `/actuator/health/liveness`.
4. WHEN o contêiner recebe o sinal de parada THEN o sistema SHALL concluir as requisições em andamento antes de encerrar.
5. WHEN o `docker compose up` sobe o ambiente THEN o serviço `app` SHALL aparecer `healthy` depois de iniciar.

---

## Requirement Traceability

| Requirement ID | Story | Status |
| --- | --- | --- |
| REF-01 a REF-05 | P1: Código mais claro sem mudar o comportamento | Implemented |
| CNT-01 a CNT-04 | P1: Contêiner pronto para orquestração | Implemented |

## Success Criteria

- [ ] `./mvnw verify` verde no CI, com cobertura de `domain` e `application` acima de 80%.
- [ ] `ArquiteturaTest` sem regra nova violada.
- [ ] Trivy sem o achado `DS-0026`.
