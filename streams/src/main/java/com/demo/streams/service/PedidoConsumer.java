package com.demo.streams.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.stream.StreamListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class PedidoConsumer implements StreamListener<String, MapRecord<String, String, String>> {

    private final StringRedisTemplate redisTemplate;

    @Value("${stream.key}")
    private String streamKey;

    @Value("${stream.group}")
    private String group;

    public PedidoConsumer(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public void onMessage(MapRecord<String, String, String> record) {
        log.info(">>> [RECEBIDO] id={} | dados={}", record.getId(), record.getValue());

        // Simula tempo de processamento
        try {
            Thread.sleep(500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // XACK — confirma para o Redis que a mensagem foi processada com sucesso.
        // Sem o XACK, a mensagem fica "pendente" no consumer group e pode ser
        // reentregue se o consumidor cair antes de processar.
        redisTemplate.opsForStream().acknowledge(streamKey, group, record.getId());
        log.info("<<< [CONFIRMADO] id={} (XACK)", record.getId());
    }
}
