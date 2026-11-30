package br.com.fiap.oficina.infrastructure.config;

import br.com.fiap.oficina.application.estoque.AtualizarItem;
import br.com.fiap.oficina.application.estoque.BaixarItens;
import br.com.fiap.oficina.application.estoque.CadastrarItem;
import br.com.fiap.oficina.application.estoque.ConsultarItens;
import br.com.fiap.oficina.application.estoque.RegistrarEntrada;
import br.com.fiap.oficina.application.estoque.RemoverItem;
import br.com.fiap.oficina.domain.estoque.ItemEstoqueRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Casos de uso do contexto Gestão de Peças e Insumos
@Configuration
public class EstoqueBeanConfig {

    @Bean
    CadastrarItem cadastrarItem(ItemEstoqueRepository itens) {
        return new CadastrarItem(itens);
    }

    @Bean
    AtualizarItem atualizarItem(ItemEstoqueRepository itens) {
        return new AtualizarItem(itens);
    }

    @Bean
    ConsultarItens consultarItens(ItemEstoqueRepository itens) {
        return new ConsultarItens(itens);
    }

    @Bean
    RemoverItem removerItem(ItemEstoqueRepository itens) {
        return new RemoverItem(itens);
    }

    @Bean
    BaixarItens baixarItens(ItemEstoqueRepository itens) {
        return new BaixarItens(itens);
    }

    @Bean
    RegistrarEntrada registrarEntrada(ItemEstoqueRepository itens) {
        return new RegistrarEntrada(itens);
    }
}
