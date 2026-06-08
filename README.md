# Spring Boot + Redis — Demo de Cache

Projeto de estudo para aprender como integrar **Redis** como camada de cache em uma API REST com Spring Boot.

## O que este projeto demonstra

| Conceito | Anotação | Onde ver no código |
|---|---|---|
| Ler do cache (ou popular se vazio) | `@Cacheable` | `ProdutoService.buscarPorId` |
| Atualizar cache sem remover | `@CachePut` | `ProdutoService.atualizar` |
| Remover entrada específica do cache | `@CacheEvict` | `ProdutoService.deletar` |
| Combinar múltiplas operações de cache | `@Caching` | `ProdutoService.atualizar`, `deletar` |
| TTL por cache | `RedisCacheConfiguration` | `RedisConfig.java` |
| Serialização JSON no Redis | `GenericJackson2JsonRedisSerializer` | `RedisConfig.java` |

O método `simulateSlowQuery()` adiciona um delay de **2 segundos** para deixar o ganho de performance visível na prática: a primeira chamada demora ~2s, as seguintes respondem em menos de 10ms.

## Stack

- Java 17
- Spring Boot 3.2.5
- Spring Data Redis (cliente Lettuce)
- Spring Cache
- H2 (banco em memória — sem instalação)
- Lombok
- Docker (para o Redis)

## Pré-requisitos

- Java 17+
- Maven
- Docker

## Como rodar

**1. Suba o Redis com Docker**
```bash
docker-compose up -d
```

**2. Inicie a aplicação**
```bash
./mvnw spring-boot:run
```

A aplicação sobe em `http://localhost:8080`.  
Três produtos são inseridos automaticamente no banco ao iniciar (`DataLoader.java`).

## Endpoints

| Método | URL | Descrição |
|---|---|---|
| `GET` | `/produtos` | Lista todos (cache `produtos-lista`, TTL 30s) |
| `GET` | `/produtos/{id}` | Busca por ID (cache `produtos`, TTL 60s) |
| `POST` | `/produtos` | Cria produto e invalida cache da lista |
| `PUT` | `/produtos/{id}` | Atualiza produto e cache |
| `DELETE` | `/produtos/{id}` | Remove produto e cache |

## Exemplos de uso (Git Bash / Linux / Mac)

**Listar todos**
```bash
curl http://localhost:8080/produtos
```

**Buscar por ID** — chame duas vezes e compare o tempo de resposta
```bash
curl http://localhost:8080/produtos/1
curl http://localhost:8080/produtos/1
```

**Criar produto**
```bash
curl -X POST http://localhost:8080/produtos \
  -H "Content-Type: application/json" \
  -d '{"nome":"Monitor","descricao":"LG 27 4K","preco":2499.99,"estoque":15}'
```

**Atualizar produto**
```bash
curl -X PUT http://localhost:8080/produtos/1 \
  -H "Content-Type: application/json" \
  -d '{"nome":"Notebook Pro","descricao":"Dell XPS atualizado","preco":8999.99,"estoque":5}'
```

**Deletar produto**
```bash
curl -X DELETE http://localhost:8080/produtos/1
```

## Inspecionando o Redis

```bash
# Ver todas as chaves em cache
docker exec spring-redis-demo redis-cli KEYS "*"

# Ver o valor JSON de um produto
docker exec spring-redis-demo redis-cli GET "produtos::1"

# Ver o TTL restante de uma chave (em segundos)
docker exec spring-redis-demo redis-cli TTL "produtos::1"

# Limpar todo o cache manualmente
docker exec spring-redis-demo redis-cli FLUSHALL
```

## Console H2

Acesse `http://localhost:8080/h2-console` com as configurações:

| Campo | Valor |
|---|---|
| JDBC URL | `jdbc:h2:mem:demodb` |
| User Name | `sa` |
| Password | *(vazio)* |

## Estrutura do projeto

```
src/main/java/com/demo/springredis/
├── SpringRedisApplication.java   # Entry point — @EnableCaching aqui
├── config/
│   ├── RedisConfig.java          # TTL e serialização JSON por cache
│   └── DataLoader.java           # Popula 3 produtos ao iniciar
├── controller/
│   └── ProdutoController.java    # Endpoints REST
├── model/
│   └── Produto.java              # Entidade JPA + Serializable (obrigatório para o Redis)
├── repository/
│   └── ProdutoRepository.java    # Spring Data JPA
└── service/
    └── ProdutoService.java       # Lógica de cache com @Cacheable, @CachePut, @CacheEvict
```
