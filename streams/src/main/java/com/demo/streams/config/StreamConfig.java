package com.demo.streams.config;

import com.demo.streams.service.PedidoConsumer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.stream.Consumer;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.ReadOffset;
import org.springframework.data.redis.connection.stream.StreamOffset;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.stream.StreamMessageListenerContainer;
import org.springframework.data.redis.stream.StreamMessageListenerContainer.StreamMessageListenerContainerOptions;

import java.time.Duration;
import java.util.Map;

@Configuration
public class StreamConfig {

    @Value("${stream.key}")
    private String streamKey;

    @Value("${stream.group}")
    private String group;

    @Value("${stream.consumer}")
    private String consumer;

    /**
     * Cria e inicia o container que fica em loop lendo novas mensagens do stream
     * (equivalente a um XREADGROUP em loop).
     *
     * destroyMethod="stop" garante que o container é encerrado ao parar a aplicação.
     */
    @Bean(destroyMethod = "stop")
    public StreamMessageListenerContainer<String, MapRecord<String, String, String>> listenerContainer(
            RedisConnectionFactory factory,
            StringRedisTemplate redisTemplate,
            PedidoConsumer pedidoConsumer) {

        inicializarStream(redisTemplate);

        var options = StreamMessageListenerContainerOptions
                .<String, MapRecord<String, String, String>>builder()
                .pollTimeout(Duration.ofMillis(200))
                .build();

        var container = StreamMessageListenerContainer.create(factory, options);

        // Registra o consumidor: lê a partir da última mensagem confirmada pelo grupo
        container.receive(
            Consumer.from(group, consumer),
            StreamOffset.create(streamKey, ReadOffset.lastConsumed()),
            pedidoConsumer
        );

        container.start();
        return container;
    }

    /**
     * Garante que o stream e o consumer group existem antes de iniciar o listener.
     * XGROUP CREATE key group $ MKSTREAM
     */
    private void inicializarStream(StringRedisTemplate redisTemplate) {
        if (!Boolean.TRUE.equals(redisTemplate.hasKey(streamKey))) {
            // Stream não existe: cria com uma mensagem inicial e configura o grupo
            var initId = redisTemplate.opsForStream()
                    .add(streamKey, Map.of("_init", "stream-criado"));
            try {
                redisTemplate.opsForStream().createGroup(streamKey, ReadOffset.from("0-0"), group);
                // Marca a mensagem de init como processada para não ser entregue ao consumidor
                redisTemplate.opsForStream().acknowledge(streamKey, group, initId);
            } catch (Exception ignored) {}
        } else {
            // Stream já existe: apenas garante que o grupo existe
            try {
                redisTemplate.opsForStream().createGroup(streamKey, ReadOffset.latest(), group);
            } catch (Exception ignored) {
                // Grupo já existe — tudo bem
            }
        }
    }
}
