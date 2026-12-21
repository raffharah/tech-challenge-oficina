package br.com.fiap.oficina.infrastructure.http.ordemservico;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.fiap.oficina.infrastructure.TestcontainersConfig;
import com.jayway.jsonpath.JsonPath;
import java.time.Clock;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
class ConsultaClienteIT {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @MockitoBean
    Clock clock;

    @BeforeEach
    void prepararBanco() {
        jdbc.execute("truncate table ordem_servico, veiculo, cliente, servico, item_estoque restart identity cascade");
        jdbc.update("insert into cliente (nome, cpf_cnpj) values ('Maria', '52998224725')");
        jdbc.update("insert into veiculo (placa, marca, modelo, ano, cliente_id) values ('ABC1D23', 'Fiat', 'Uno', 2020, 1)");
        jdbc.update("insert into servico (nome, valor_padrao) values ('Troca de oleo', 100.00)");
        jdbc.update("insert into item_estoque (sku, nome, tipo, preco_venda, saldo_fisico) values ('OLE-1', 'Oleo', 'INSUMO', 35.50, 10)");
    }

    private void em(String instante) {
        when(clock.instant()).thenReturn(Instant.parse(instante));
    }

    private int abrir(String instante) throws Exception {
        em(instante);
        String corpo = mvc.perform(post("/ordens-servico").with(jwt()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cliente\":{\"nome\":\"Cliente\",\"cpfCnpj\":\"52998224725\",\"email\":\"maria@oficina.com\"},\"veiculo\":{\"placa\":\"ABC1D23\",\"marca\":\"Fiat\",\"modelo\":\"Uno\",\"ano\":2020},\"servicos\":[1],\"itens\":[{\"itemId\":1,\"quantidade\":1}]}"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(corpo, "$.id");
    }

    private void orcar(int id, String instante) throws Exception {
        em(instante);
        mvc.perform(post("/ordens-servico/" + id + "/diagnostico").with(jwt())).andExpect(status().isOk());
        jdbc.update("delete from ordem_servico_servico");
        jdbc.update("delete from ordem_servico_item");
        mvc.perform(post("/ordens-servico/" + id + "/servicos").with(jwt())
                .contentType(MediaType.APPLICATION_JSON).content("{\"servicoId\":1}"));
        mvc.perform(post("/ordens-servico/" + id + "/orcamento").with(jwt())).andExpect(status().isOk());
    }

    private void executar(int id, String aprovacao, String finalizacao) throws Exception {
        orcar(id, aprovacao);
        em(aprovacao);
        mvc.perform(post("/cliente/ordens-servico/" + id + "/decisao")
                .contentType(MediaType.APPLICATION_JSON).content("{\"cpfCnpj\":\"52998224725\",\"decisao\":\"APROVADO\"}")).andExpect(status().isOk());
        if (finalizacao != null) {
            em(finalizacao);
            mvc.perform(post("/ordens-servico/" + id + "/finalizacao").with(jwt())).andExpect(status().isOk());
        }
    }

    @Test
    void titularComCpfMascaradoRecebeAndamentoEOrcamento() throws Exception {
        int id = abrir("2026-01-10T10:00:00Z");
        orcar(id, "2026-01-10T11:00:00Z");

        mvc.perform(get("/cliente/ordens-servico/" + id).param("cpfCnpj", "529.982.247-25"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("AGUARDANDO_APROVACAO"))
                .andExpect(jsonPath("$.historico.length()").value(3))
                .andExpect(jsonPath("$.servicos[0].nome").value("Troca de oleo"))
                .andExpect(jsonPath("$.total").value(100.00));
    }

    @Test
    void outroCpfEOrdemInexistenteRetornam404ComCorpoIdentico() throws Exception {
        int id = abrir("2026-01-10T10:00:00Z");

        String outroCpf = mvc.perform(get("/cliente/ordens-servico/" + id).param("cpfCnpj", "11144477735"))
                .andExpect(status().isNotFound()).andReturn().getResponse().getContentAsString();
        String inexistente = mvc.perform(get("/cliente/ordens-servico/999").param("cpfCnpj", "52998224725"))
                .andExpect(status().isNotFound()).andReturn().getResponse().getContentAsString();

        org.assertj.core.api.Assertions.assertThat(outroCpf).isEqualTo(inexistente).contains("nao encontrada");
    }

    @Test
    void cpfComFormatoInvalidoRetorna422() throws Exception {
        mvc.perform(get("/cliente/ordens-servico/1").param("cpfCnpj", "123"))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(get("/cliente/ordens-servico").param("cpfCnpj", "123"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void titularListaSoAsPropriasOrdensSemToken() throws Exception {
        jdbc.update("insert into cliente (nome, cpf_cnpj) values ('Joao', '11144477735')");
        jdbc.update("insert into veiculo (placa, marca, modelo, ano, cliente_id) values ('XYZ9K88', 'VW', 'Gol', 2019, 2)");
        int primeira = abrir("2026-01-10T10:00:00Z");
        em("2026-01-11T10:00:00Z");
        mvc.perform(post("/ordens-servico").with(jwt()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"cliente\":{\"nome\":\"Cliente\",\"cpfCnpj\":\"11144477735\",\"email\":\"joao@oficina.com\"},\"veiculo\":{\"placa\":\"XYZ9K88\",\"marca\":\"Fiat\",\"modelo\":\"Uno\",\"ano\":2020},\"servicos\":[1],\"itens\":[{\"itemId\":1,\"quantidade\":1}]}")).andExpect(status().isCreated());
        int segunda = abrir("2026-01-12T10:00:00Z");
        orcar(segunda, "2026-01-12T11:00:00Z");

        mvc.perform(get("/cliente/ordens-servico").param("cpfCnpj", "529.982.247-25"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.itens[0].id").value(segunda))
                .andExpect(jsonPath("$.itens[0].status").value("AGUARDANDO_APROVACAO"))
                .andExpect(jsonPath("$.itens[0].total").value(100.00))
                .andExpect(jsonPath("$.itens[1].id").value(primeira))
                .andExpect(jsonPath("$.itens[0].abertaEm").value("2026-01-12T10:00:00Z"))
                .andExpect(jsonPath("$.itens[1].status").value("RECEBIDA"))
                .andExpect(jsonPath("$.itens[1].abertaEm").value("2026-01-10T10:00:00Z"));
    }

    @Test
    void titularSemOrdensRecebePaginaVaziaEFaltaDeCpfRetorna400() throws Exception {
        mvc.perform(get("/cliente/ordens-servico").param("cpfCnpj", "11144477735"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0));
        mvc.perform(get("/cliente/ordens-servico")).andExpect(status().isBadRequest());
    }
}
