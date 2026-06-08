package com.demo.springredis.config;

import com.demo.springredis.model.Produto;
import com.demo.springredis.repository.ProdutoRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class DataLoader implements CommandLineRunner {

    private final ProdutoRepository repository;

    public DataLoader(ProdutoRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        repository.save(Produto.builder()
                .nome("Notebook").descricao("Dell XPS 15 — i7 32GB")
                .preco(new BigDecimal("7999.99")).estoque(10).build());

        repository.save(Produto.builder()
                .nome("Mouse").descricao("Logitech MX Master 3")
                .preco(new BigDecimal("599.99")).estoque(50).build());

        repository.save(Produto.builder()
                .nome("Teclado").descricao("Keychron K2 — Switch Red")
                .preco(new BigDecimal("499.99")).estoque(30).build());

        System.out.println(">>> 3 produtos carregados no H2.");
    }
}
