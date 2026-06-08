package com.demo.springredis.service;

import com.demo.springredis.model.Produto;
import com.demo.springredis.repository.ProdutoRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProdutoService {

    private final ProdutoRepository repository;

    public ProdutoService(ProdutoRepository repository) {
        this.repository = repository;
    }

    // ── @Cacheable: na primeira chamada vai ao banco; nas seguintes retorna do Redis
    @Cacheable(value = "produtos", key = "#id")
    public Produto buscarPorId(Long id) {
        simulateSlowQuery();
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Produto não encontrado: " + id));
    }

    // ── Sem cache — para demonstrar a diferença de velocidade
    @Cacheable(value = "produtos-lista")
    public List<Produto> listarTodos() {
        simulateSlowQuery();
        return repository.findAll();
    }

    // ── @CacheEvict: limpa toda a lista ao criar um produto novo
    @CacheEvict(value = "produtos-lista", allEntries = true)
    public Produto criar(Produto produto) {
        return repository.save(produto);
    }

    // ── @CachePut: atualiza o cache do produto individual + invalida a lista
    @Caching(
        put  = @CachePut(value = "produtos", key = "#id"),
        evict = @CacheEvict(value = "produtos-lista", allEntries = true)
    )
    public Produto atualizar(Long id, Produto dados) {
        Produto existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Produto não encontrado: " + id));
        existente.setNome(dados.getNome());
        existente.setDescricao(dados.getDescricao());
        existente.setPreco(dados.getPreco());
        existente.setEstoque(dados.getEstoque());
        return repository.save(existente);
    }

    // ── @CacheEvict: remove do Redis ao deletar
    @Caching(evict = {
        @CacheEvict(value = "produtos", key = "#id"),
        @CacheEvict(value = "produtos-lista", allEntries = true)
    })
    public void deletar(Long id) {
        repository.deleteById(id);
    }

    // Simula uma query lenta para tornar o cache visível
    private void simulateSlowQuery() {
        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
