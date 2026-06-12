# Spring Boot + Redis — Estudos

Repositório de estudos para aprender diferentes usos do Redis com Spring Boot.
Cada módulo é um projeto independente que demonstra um conjunto de conceitos.

## Estrutura

```
spring-redis/
├── docker-compose.yml   ← Redis compartilhado entre os módulos
├── cache/               ← Módulo 1: Redis como cache
└── streams/             ← Módulo 2: Redis Streams como fila
```

## Como subir o Redis

```bash
docker-compose up -d
```

---

## Módulo 1 — Cache

> `cache/` · porta **8080**

Demonstra o uso do Redis como camada de cache sobre um banco relacional (H2).

### Conceitos

| Conceito | Anotação | O que faz |
|---|---|---|
| Ler do cache (ou popular) | `@Cacheable` | 1ª chamada vai ao banco; seguintes vêm do Redis |
| Atualizar sem remover | `@CachePut` | Salva no banco e atualiza o Redis ao mesmo tempo |
| Remover entrada | `@CacheEvict` | Apaga do Redis ao deletar/criar |
| Combinar operações | `@Caching` | Agrupa múltiplas anotações de cache |
| TTL por cache | `RedisCacheConfiguration` | `produtos`=60s, `produtos-lista`=30s |
| Serialização JSON | `GenericJackson2JsonRedisSerializer` | Valor legível no redis-cli |

O método `simulateSlowQuery()` adiciona 2s de delay proposital — fica evidente quando a resposta vem do banco vs do Redis.

### Rodar

```bash
cd cache
../mvnw spring-boot:run
```

### Endpoints

| Método | URL | Descrição |
|---|---|---|
| `GET` | `/produtos` | Lista todos (cache `produtos-lista`, TTL 30s) |
| `GET` | `/produtos/{id}` | Busca por ID (cache `produtos`, TTL 60s) |
| `POST` | `/produtos` | Cria e invalida cache da lista |
| `PUT` | `/produtos/{id}` | Atualiza produto e cache |
| `DELETE` | `/produtos/{id}` | Remove produto e cache |

### Exemplos

```bash
# 1ª chamada: ~2s (banco) | 2ª chamada: <10ms (Redis)
curl http://localhost:8080/produtos/1
curl http://localhost:8080/produtos/1

curl -X POST http://localhost:8080/produtos \
  -H "Content-Type: application/json" \
  -d '{"nome":"Monitor","descricao":"LG 27 4K","preco":2499.99,"estoque":15}'

curl -X PUT http://localhost:8080/produtos/1 \
  -H "Content-Type: application/json" \
  -d '{"nome":"Notebook Pro","descricao":"Dell XPS atualizado","preco":8999.99,"estoque":5}'

curl -X DELETE http://localhost:8080/produtos/1
```

### Console H2

`http://localhost:8080/h2-console` → JDBC URL: `jdbc:h2:mem:demodb` · User: `sa` · Password: *(vazio)*

---

## Módulo 2 — Streams

> `streams/` · porta **8081**

Demonstra o uso do Redis Streams como fila de mensagens com consumer groups.

### Conceitos

| Comando Redis | Onde no código | O que faz |
|---|---|---|
| `XADD` | `PedidoProducer.publicar` | Adiciona mensagem ao stream |
| `XREADGROUP` | `StreamMessageListenerContainer` | Consumer group lê mensagens |
| `XACK` | `PedidoConsumer.onMessage` | Confirma que a mensagem foi processada |
| `XRANGE` | `GET /pedidos/stream` | Lê o histórico completo do stream |
| `XPENDING` | `GET /pedidos/pendentes` | Mensagens entregues mas não confirmadas |

**Consumer group** garante que cada mensagem seja processada por apenas um consumidor — mesmo se houver vários rodando em paralelo.

**XACK** é o que diferencia Streams de Pub/Sub: sem o ACK, a mensagem fica "pendente" e pode ser reentregue se o consumidor cair.

### Rodar

```bash
cd streams
../mvnw spring-boot:run
```

### Endpoints

| Método | URL | Descrição |
|---|---|---|
| `POST` | `/pedidos` | Publica pedido no stream (XADD) |
| `GET` | `/pedidos/stream` | Histórico completo do stream (XRANGE) |
| `GET` | `/pedidos/pendentes` | Mensagens entregues e não confirmadas (XPENDING) |
| `GET` | `/pedidos/info` | Resumo: total de mensagens e pendentes |

### Exemplos

```bash
# Publica pedidos no stream
curl -X POST http://localhost:8081/pedidos \
  -H "Content-Type: application/json" \
  -d '{"produto":"Notebook","quantidade":1,"cliente":"Artur"}'

curl -X POST http://localhost:8081/pedidos \
  -H "Content-Type: application/json" \
  -d '{"produto":"Mouse","quantidade":2,"cliente":"Ana"}'

# Vê todos os pedidos publicados
curl http://localhost:8081/pedidos/stream

# Vê estado do stream (total, pendentes)
curl http://localhost:8081/pedidos/info
```

### Inspecionando no redis-cli

```bash
# Ver todas as mensagens do stream
docker exec spring-redis-demo redis-cli XRANGE pedidos-stream - +

# Ver info do consumer group
docker exec spring-redis-demo redis-cli XINFO GROUPS pedidos-stream

# Ver mensagens pendentes (entregues, não confirmadas)
docker exec spring-redis-demo redis-cli XPENDING pedidos-stream pedidos-group - + 10
```

---

## Próximos módulos (sugestões)

| Módulo | Conceito |
|---|---|
| `pub-sub/` | Redis Pub/Sub — broadcast de eventos em tempo real |
| `rate-limit/` | Rate limiting com contadores e expiração (`INCR` + `EXPIRE`) |
| `session/` | Sessões HTTP persistidas no Redis (`spring-session-data-redis`) |
| `leaderboard/` | Ranking com Sorted Sets (`ZADD`, `ZRANK`, `ZRANGE`) |
