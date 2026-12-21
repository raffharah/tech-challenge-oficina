# Sistema de Gestão de Oficina Mecânica

Back-end MVP para apoiar o atendimento e a execução de serviços de uma oficina mecânica, desenvolvido como Tech Challenge da Fase 1 do curso SOAT — Software Architecture, da FIAP.

## Objetivo

Organizar o atendimento da oficina e o ciclo de vida das Ordens de Serviço (OS), reduzindo falhas no controle de clientes, veículos, serviços, peças e insumos. A solução permite acompanhar o andamento do trabalho, gerar e obter aprovação de orçamentos e apoiar a gestão administrativa com validações e autenticação.

## Solução

Back-end monolítico modular com API REST. O MVP implementa três contextos do domínio:

- **Gestão de Clientes e Veículos (`cliente`):** cadastro de clientes identificados por CPF/CNPJ validado e de veículos identificados por placa (padrão antigo e Mercosul).
- **Gestão de Ordens de Serviço (`ordemservico`):** catálogo de serviços, abertura da OS, inclusão de serviços, peças e insumos, orçamento automático, aprovação ou rejeição pelo cliente, execução, finalização, entrega, acompanhamento e tempo médio de execução.
- **Gestão de Peças e Insumos (`estoque`):** cadastro de itens, entrada manual e baixa de saldo físico.

O contexto **Cobrança e Faturamento (`cobranca`)** está mapeado no DDD, mas fica fora do MVP (pacotes reservados, sem implementação). O escopo e as decisões que o recortam estão em [`.specs/ROADMAP.md`](.specs/ROADMAP.md) e [`.specs/STATE.md`](.specs/STATE.md).

### Fluxo da Ordem de Serviço

```text
RECEBIDA → EM_DIAGNOSTICO → AGUARDANDO_APROVACAO → EM_EXECUCAO → FINALIZADA → ENTREGUE
                                      └──────────→ CANCELADA (orçamento rejeitado)
```

| Ação | Endpoint | Status resultante |
| --- | --- | --- |
| Abrir OS com dados do cliente, do veículo, serviços e peças (cadastra cliente e veículo novos) | `POST /ordens-servico` | `RECEBIDA` |
| Iniciar o diagnóstico | `POST /ordens-servico/{id}/diagnostico` | `EM_DIAGNOSTICO` |
| Incluir/remover serviços e itens | `POST`/`DELETE /ordens-servico/{id}/servicos` e `/itens` | `EM_DIAGNOSTICO` |
| Gerar orçamento (serviços + itens) | `POST /ordens-servico/{id}/orcamento` | `AGUARDANDO_APROVACAO` |
| Cliente aprova (baixa o estoque, tudo ou nada) | `POST /cliente/ordens-servico/{id}/decisao` com `{"cpfCnpj", "decisao": "APROVADO"}` | `EM_EXECUCAO` |
| Cliente rejeita | `POST /cliente/ordens-servico/{id}/decisao` com `{"cpfCnpj", "decisao": "RECUSADO"}` | `CANCELADA` |
| Finalizar os serviços | `POST /ordens-servico/{id}/finalizacao` | `FINALIZADA` |
| Entregar o veículo | `POST /ordens-servico/{id}/entrega` | `ENTREGUE` |

As transições são validadas no agregado `OrdemServico`; qualquer transição fora dessa sequência responde `422 TRANSICAO_INVALIDA`. Na aprovação, se algum item não tiver saldo físico suficiente, nada é baixado, a OS permanece em `AGUARDANDO_APROVACAO` e a resposta `422 SALDO_INSUFICIENTE` lista os itens em falta.

## Arquitetura

Monólito modular com DDD e Clean Architecture. Um único deployable; os contextos ficam isolados por subpacote dentro de cada camada, e a dependência segue `infrastructure` → `application` → `domain`:

- **`domain`:** Java puro. Entidades, objetos de valor (`CpfCnpj`, `Placa`), regras de negócio, exceções e interfaces (repositórios e portas).
- **`application`:** Java puro. Um caso de uso por classe (`AbrirOrdemServico`, `AprovarOrcamento`, `BaixarItens`), com método `executar`, recebendo e devolvendo DTOs.
- **`infrastructure`:** Spring e tecnologia. `http/` (controllers, requests validados, tratamento de erros), `db/` (entidades JPA e implementações dos repositórios), `gateway/` (implementações das portas entre contextos) e `config/` (beans, segurança e OpenAPI).

Um contexto usa outro apenas por uma porta declarada no próprio domínio: a OS consulta e baixa itens pela porta `EstoqueDeItens`, implementada em `infrastructure/gateway/estoque`. A transação abre no controller (`@Transactional`), de modo que aprovar o orçamento e baixar o estoque são atômicos. Essas regras são verificadas por testes ArchUnit ([`ArquiteturaTest`](src/test/java/br/com/fiap/oficina/ArquiteturaTest.java)).

Diagramas C4 em [`docs/ddd/c4/`](docs/ddd/c4/) e fluxos de negócio em [`docs/ddd/event-storming/`](docs/ddd/event-storming/).

## Tecnologias

- Java 21 e Spring Boot 4.1.2;
- Maven (com Maven Wrapper);
- Spring MVC, Bean Validation e Spring Data JPA;
- PostgreSQL 16 e Flyway;
- Spring Security OAuth2 Resource Server (JWT);
- Spring Boot Actuator (saúde da aplicação);
- Springdoc OpenAPI (Swagger UI);
- JUnit 5, AssertJ, Spring Boot Test, Testcontainers e ArchUnit;
- JaCoCo para cobertura;
- Docker e Docker Compose.

## Pré-requisitos

- Docker com Docker Compose v2 (suficiente para subir o ambiente completo);
- JDK 21 para executar fora do Docker ou rodar os testes (os testes de integração também exigem Docker em execução);
- Acesso à internet na primeira execução para baixar imagens, o Maven e as dependências.

## Como executar com Docker Compose

```bash
docker compose up --build
```

O Compose sobe, nesta ordem:

| Serviço | Imagem | Papel |
| --- | --- | --- |
| `postgres` | `postgres:16-alpine` | Banco de dados, com volume `postgres-data` |
| `migration` | `flyway/flyway:12.4.0-alpine` | Aplica as migrations de `src/main/resources/db/migration` e encerra |
| `seed` | `postgres:16-alpine` | Executa os arquivos de `docker/seed/` (catálogo, clientes e veículos) em uma transação e encerra |
| `mailpit` | `axllent/mailpit:v1.27` | Caixa de e-mail local: recebe os e-mails de mudança de status da OS (SMTP na 1025, interna) |
| `app` | build do `Dockerfile` | API na porta 8080, iniciada após o seed; o Flyway da aplicação fica desligado, pois o schema é do serviço `migration` |

O seed é idempotente: ao subir de novo, itens, serviços, clientes e veículos já existentes não são alterados, preservando o saldo movimentado pelo uso e o e-mail gravado na abertura da OS. Para recriar o banco do zero, use `docker compose down -v`.

O `app` fica `healthy` quando responde em `/actuator/health/liveness` (`HEALTHCHECK` do `Dockerfile`), reinicia sozinho se cair (`restart: unless-stopped`) e, ao parar, termina as requisições em andamento (desligamento gracioso: até 20 s por fase, dentro dos 30 s que o Compose espera). A JVM dimensiona a memória pelo limite do contêiner (`-XX:MaxRAMPercentage=75`).

Variáveis opcionais (com padrão para demonstração): `DB_NAME`, `DB_USER`, `DB_PASSWORD`, `APP_PORT`, `MAILPIT_PORT`, `JWT_SEGREDO` e `NOTIFICACAO_REMETENTE` (remetente dos e-mails de status).

### Catálogo inicial

O seed cadastra 16 itens de estoque (peças e insumos) e 4 serviços. O valor padrão do serviço corresponde à mão de obra; peças e insumos são incluídos na OS separadamente. O kit sugerido de cada serviço está abaixo e comentado em `docker/seed/01_item_estoque.sql`:

| Serviço | Mão de obra | Kit sugerido |
| --- | --- | --- |
| Troca de óleo do motor e filtro | R$ 90,00 | `INS-OLEO-5W30-1L` ×4, `PEC-FILTRO-OLEO-3/4UNF` ×1, `PEC-ARRUELA-BUJAO-M14` ×1 |
| Substituição de pastilhas e fluido de freio dianteiro | R$ 180,00 | `PEC-PASTILHA-FREIO-DIANT` ×1, `INS-FLUIDO-FREIO-DOT4-500ML` ×1, `INS-LIMPA-FREIO-300ML` ×1 (discos `PEC-DISCO-FREIO-DIANT` ×2 se abaixo da espessura mínima) |
| Substituição da correia dentada e bomba d'água | R$ 380,00 | `PEC-KIT-CORREIA-DENTADA` ×1, `PEC-BOMBA-DAGUA` ×1, `INS-ADITIVO-RADIADOR-1L` ×2 |
| Revisão do sistema de ignição e admissão | R$ 150,00 | `PEC-VELA-IGNICAO-IRIDIO` ×4, `PEC-CABO-VELA-JOGO` ×1, `PEC-FILTRO-AR-MOTOR` ×1, `INS-LIMPA-TBI-300ML` ×1 |

Também há insumos de uso geral: `INS-GRAXA-LITIO-500G` e `INS-DESENGRIPANTE-300ML`. Clientes e veículos de demonstração (`docker/seed/03_cliente.sql` e `04_veiculo.sql`), prontos para abrir OS e receber os e-mails de status no Mailpit:

| Cliente | CPF/CNPJ | E-mail | Veículos |
| --- | --- | --- | --- |
| Carlos Andrade | `529.982.247-25` | `carlos.andrade@email.com` | `BRA2E19` Volkswagen Gol 1.0 2019 |
| Mariana Souza | `390.533.447-05` | `mariana.souza@email.com` | `ABC1234` Fiat Uno 2012, `RIO2A18` Honda Civic 2021 |
| Transportes Rápido Ltda | `11.222.333/0001-81` | `frota@rapido.com.br` | `QRS4F56` Mercedes-Benz Sprinter 2020 |
| João Lima | `123.456.789-09` | sem e-mail (a abertura grava o informado) | `DEF5678` Chevrolet Onix 2016 |

O CPF `111.444.777-35` é válido e não está cadastrado, para testar cliente inexistente.

## Como executar sem Docker

Com um PostgreSQL acessível em `localhost:5432/oficina` (ou configurado via `DB_URL`, `DB_USER` e `DB_PASSWORD`), a aplicação aplica as migrations ao iniciar:

```bash
./mvnw spring-boot:run
```

No Windows, use:

```powershell
.\mvnw.cmd spring-boot:run
```

Também é possível empacotar a aplicação com `./mvnw package` e executar o JAR gerado em `target/`. Nesse modo o seed não é aplicado; rode os arquivos de `docker/seed/` em ordem com `psql` se quiser a base inicial.

## Testes

```bash
# Unitários (*Test) e de arquitetura (ArchUnit)
./mvnw test

# Unitários + integração (*IT, Testcontainers) + verificação de cobertura
./mvnw verify
```

| Tipo | Sufixo | Onde | Executa em |
| --- | --- | --- | --- |
| Unitário | `*Test` | `domain` e `application`, sem Spring nem banco (repositórios em memória) | `./mvnw test` |
| Arquitetura | `*Test` | `ArquiteturaTest`, regras de camadas e isolamento de contextos | `./mvnw test` |
| Integração | `*IT` | `infrastructure`, API + PostgreSQL real via Testcontainers | `./mvnw verify` |

Os testes de integração sobem um PostgreSQL com Testcontainers e exigem Docker em execução. O JaCoCo gera o relatório em `target/site/jacoco/index.html`, e `./mvnw verify` falha se algum pacote de `domain` ou `application` ficar abaixo de 80% de cobertura de linhas.

## Integração contínua (CI)

O pipeline fica em [`.github/workflows/ci.yml`](.github/workflows/ci.yml) e roda no GitHub Actions a cada pull request para `main`, a cada push em `main` e sob demanda (aba **Actions** → **CI** → **Run workflow**).

| Job | Depende de | O que faz |
| --- | --- | --- |
| Build e testes | — | Java 21 com cache do Maven; `./mvnw -B verify` (unitários, ArchUnit, integração com Testcontainers e cobertura mínima de 80%); publica os relatórios de teste e de cobertura como artefatos da execução, por 7 dias |
| Build da imagem Docker | Build e testes | Constrói a imagem com o mesmo `Dockerfile` do Compose, reaproveitando camadas pelo cache do GitHub Actions. A imagem ainda não é publicada em registry |

Um push novo na mesma branch cancela a execução anterior em andamento. Publicação da imagem, deploy no cluster Kubernetes, deploy do banco e aplicação dos manifestos entram como jobs seguintes, depois da imagem.

## API e autenticação

Com a aplicação em execução:

- Swagger UI: <http://localhost:8080/swagger-ui/index.html>
- Especificação OpenAPI: <http://localhost:8080/v3/api-docs>
- Caixa de e-mail (Mailpit): <http://localhost:8025>
- Saúde: <http://localhost:8080/actuator/health>, com `/liveness` (a aplicação está de pé) e `/readiness` (a aplicação e o banco respondem), usadas pelo `HEALTHCHECK` e pelas probes do Kubernetes

### Obter o token

As APIs administrativas exigem JWT. O usuário de demonstração é **`funcionario`**, senha **`oficina123`** (configuráveis por `OFICINA_USUARIO` e `OFICINA_SENHA_HASH`, este último um hash BCrypt). O token vale 60 minutos.

```bash
curl -X POST http://localhost:8080/autenticacao \
  -H 'Content-Type: application/json' \
  -d '{"usuario":"funcionario","senha":"oficina123"}'
```

Envie o token retornado no cabeçalho `Authorization: Bearer <token>`. No Swagger UI, chame `POST /autenticacao`, clique em **Authorize** e cole o token.

> As credenciais e o segredo JWT padrão (`JWT_SEGREDO`) existem apenas para demonstração local. Em qualquer outro ambiente, sobrescreva-os por variáveis de ambiente.

### Rotas

| Acesso | Rotas |
| --- | --- |
| Público | `POST /autenticacao`, Swagger/OpenAPI, `GET /actuator/health` (só o status, sem detalhes; os demais endpoints do Actuator não são expostos) |
| Público (cliente da oficina) | `GET /cliente/ordens-servico?cpfCnpj=` (lista das próprias OS), `GET /cliente/ordens-servico/{id}?cpfCnpj=` (andamento), `POST /cliente/ordens-servico/{id}/decisao` (corpo `{"cpfCnpj": "...", "decisao": "APROVADO" \| "RECUSADO"}`) |
| JWT | `/clientes`, `/veiculos`, `/servicos`, `/itens` (CRUD e entradas de estoque), `/ordens-servico` (abertura, componentes, orçamento, finalização, entrega, listagem, detalhamento e `GET /ordens-servico/tempo-medio-execucao`) |

O cliente final não é autenticado no MVP (decisão AD-001 em [`.specs/STATE.md`](.specs/STATE.md)). Em vez de login, as rotas do cliente exigem o número da OS e o CPF/CNPJ do titular; se não coincidirem, a resposta é a mesma de uma OS inexistente (404), sem revelar dados.

### Erros

Todas as respostas de erro seguem o formato `{"codigo", "mensagem", "campos", "detalhes"}`:

| Status | Quando |
| --- | --- |
| 400 | Requisição inválida: campo obrigatório, JSON malformado, parâmetro de tipo inválido |
| 401 | Token ausente ou inválido |
| 404 | Recurso ou rota inexistente, seja o do caminho (`/ordens-servico/99`) ou o referenciado no corpo (`clienteId`, `servicoId`, `itemId`, serviços e itens na abertura da OS) |
| 405 / 415 | Método HTTP ou tipo de conteúdo não suportado |
| 409 | Conflito: CPF/CNPJ, placa, SKU ou nome de serviço duplicado; remoção de registro em uso |
| 422 | Regra de negócio: CPF/CNPJ ou placa inválidos, transição de status inválida, saldo insuficiente |

## Banco de dados

O banco escolhido é o **PostgreSQL 16**, pelos seguintes motivos:

- **Modelo relacional:** cliente, veículo, OS, serviços e itens de estoque são entidades fortemente relacionadas; chaves estrangeiras impedem, por exemplo, remover um serviço ou item já usado em uma OS.
- **Integridade no próprio banco:** índices únicos sem diferenciar maiúsculas (`lower(sku)`, `lower(nome)`), CPF/CNPJ e placa únicos e `check` de saldo físico não negativo e preços maiores que zero.
- **Transações ACID:** a aprovação do orçamento altera a OS e baixa o estoque de vários itens na mesma transação, tudo ou nada. O item de estoque tem controle de concorrência otimista (`versao`), evitando baixas simultâneas inconsistentes.
- **Evolução versionada:** o schema muda só por migrations Flyway (`src/main/resources/db/migration`), reproduzíveis em qualquer ambiente.
- **Mesmo motor em testes e execução:** os testes de integração usam PostgreSQL real via Testcontainers.
- **Maduro e open source**, com imagem oficial e suporte nativo do Spring Data JPA.

O banco local se chama `oficina` (usuário e senha `oficina`), com schema `public`, todos configuráveis por variáveis de ambiente.

## Estrutura do projeto

```text
.
├── .github/workflows/ci.yml         # pipeline de CI (build, testes, imagem Docker)
├── Dockerfile                       # build multi-stage (Maven + JDK 21 → JRE 21), HEALTHCHECK
├── docker-compose.yml               # postgres + migration + seed + app
├── docker/seed/                     # base inicial: itens, serviços, clientes e veículos
├── docs/
│   ├── fase1-tech-challenge.md      # enunciado
│   └── ddd/
│       ├── linguagem-ubiqua.md
│       ├── modelo-de-dominio.md     # agregados, entidades e objetos de valor ligados ao código
│       ├── c4/                      # C4: contexto, container e componentes (Mermaid)
│       └── event-storming/          # fluxo da OS e de peças e insumos
├── .specs/                          # roadmap, decisões (STATE) e specs por feature
├── src/
│   ├── main/java/br/com/fiap/oficina/
│   │   ├── domain/                  # cliente, ordemservico, estoque (cobranca reservado)
│   │   ├── application/             # casos de uso por contexto
│   │   └── infrastructure/          # http, db, gateway, config
│   ├── main/resources/
│   │   ├── application.yml
│   │   └── db/migration/            # V1..V4
│   └── test/java/br/com/fiap/oficina/   # espelha main; *Test unitários, *IT integração
├── mvnw / mvnw.cmd
└── pom.xml
```

## Documentação DDD

- [Linguagem Ubíqua e decisões do MVP](docs/ddd/linguagem-ubiqua.md)
- [Modelo de domínio: agregados, entidades e objetos de valor](docs/ddd/modelo-de-dominio.md)
- [Event Storming — fluxo de Ordem de Serviço](https://www.figma.com/board/tUNm5eJIG34rxl3cYE9nFQ/Event-storming-18SOAT?node-id=0-1&t=hixmrFlZPOJZbcMW-1)
- [Event Storming — fluxo de peças e insumos](https://www.figma.com/board/tUNm5eJIG34rxl3cYE9nFQ/Event-storming-18SOAT?node-id=2330-5454&t=wrvbbnXQTibMaU8n-1)
- [Modelo C4](https://www.figma.com/board/tUNm5eJIG34rxl3cYE9nFQ/Event-storming-18SOAT?node-id=2405-7907&t=wrvbbnXQTibMaU8n-1)

As versões exportadas dos diagramas e os arquivos Markdown de DDD estão em [`docs/ddd/`](docs/ddd/).

## Evidências da entrega

**Grupo 96**

### Integrantes
| Nome | RM | username |
|------|----|----------|
| Emigdio Bertolo Rizardi | rm377323 | emigdioriz |
| Vitória da Silva Berber | rm378173 | Vitória Berber - RM378173 |
| Matheus Luís Webber | rm378161 | Matheus Webber - rm378161 |
| Rafael Massakazo Hara | rm378138 | Hara |
| Raiana rocha oliveira | rm378287 | Rana |

### Entregáveis

- [Repositório no GitHub](https://github.com/raffharah/tech-challenge-oficina), branch `main`.
- [Relatório da análise de vulnerabilidades](docs/analise-vulnerabilidades/trivy-check.txt)
- [Link público do vídeo da entrega no YouTube](https://www.youtube.com/watch?v=hbWY0wh1k_U)
