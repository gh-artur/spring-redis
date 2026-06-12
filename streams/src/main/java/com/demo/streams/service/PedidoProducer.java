package com.demo.streams.service;

import com.demo.streams.model.Pedido;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.connection.stream.RecordId;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;

@Service
public class PedidoProducer {

    private final StringRedisTemplate redisTemplate;

    @Value("${stream.key}")
    private String streamKey;

    public PedidoProducer(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    // XADD pedidos-stream * produto "X" quantidade "2" cliente "Y" timestamp "..."
    public String publicar(Pedido pedido) {
        RecordId id = redisTemplate.opsForStream().add(
            streamKey,
            Map.of(
                "produto",    pedido.getProduto(),
                "quantidade", String.valueOf(pedido.getQuantidade()),
                "cliente",    pedido.getCliente(),
                "timestamp",  Instant.now().toString()
            )
        );
        return id.getValue();
    }
}
