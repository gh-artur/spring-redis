package com.demo.streams.controller;

import com.demo.streams.model.Pedido;
import com.demo.streams.service.PedidoProducer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Range;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.PendingMessagesSummary;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/pedidos")
public class PedidoController {

    private final PedidoProducer producer;
    private final StringRedisTemplate redisTemplate;

    @Value("${stream.key}")
    private String streamKey;

    @Value("${stream.group}")
    private String group;

    public PedidoController(PedidoProducer producer, StringRedisTemplate redisTemplate) {
        this.producer = producer;
        this.redisTemplate = redisTemplate;
    }

    // Publica no stream via XADD — retorna o ID gerado pelo Redis (ex: 1718012345678-0)
    @PostMapping
    public ResponseEntity<Map<String, String>> publicar(@RequestBody Pedido pedido) {
        String messageId = producer.publicar(pedido);
        return ResponseEntity.ok(Map.of(
            "messageId", messageId,
            "stream",    streamKey,
            "status",    "publicado"
        ));
    }

    // Lê todas as mensagens do stream via XRANGE (histórico completo)
    @GetMapping("/stream")
    public List<Map<String, String>> listarStream() {
        List<MapRecord<String, String, String>> records =
            redisTemplate.<String, String>opsForStream().range(streamKey, Range.unbounded());

        if (records == null) return List.of();

        return records.stream()
            .filter(r -> !r.getValue().containsKey("_init"))
            .map(r -> {
                Map<String, String> entry = new LinkedHashMap<>();
                entry.put("_id", r.getId().getValue());
                entry.putAll(r.getValue());
                return entry;
            })
            .collect(Collectors.toList());
    }

    // Mensagens entregues ao consumer group mas ainda não confirmadas via XACK
    // (seriam reentregues se o consumidor caísse)
    @GetMapping("/pendentes")
    public Map<String, Object> listarPendentes() {
        try {
            PendingMessagesSummary summary =
                redisTemplate.<String, String>opsForStream().pending(streamKey, group);
            return Map.of(
                "totalPendentes",  summary.getTotalPendingMessages(),
                "porConsumidor",   summary.getPendingMessagesPerConsumer()
            );
        } catch (Exception e) {
            return Map.of("totalPendentes", 0, "porConsumidor", Map.of());
        }
    }

    // Resumo do estado atual do stream
    @GetMapping("/info")
    public Map<String, Object> info() {
        long total = redisTemplate.<String, String>opsForStream().size(streamKey);
        long pendentes = 0;
        try {
            pendentes = redisTemplate.<String, String>opsForStream()
                .pending(streamKey, group)
                .getTotalPendingMessages();
        } catch (Exception ignored) {}

        return Map.of(
            "stream",         streamKey,
            "grupo",          group,
            "totalMensagens", total,
            "pendentes",      pendentes
        );
    }
}
