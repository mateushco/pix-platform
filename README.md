# PIX Platform

Solução desenvolvida para o teste prático de Senior Backend Engineer. O objetivo é reduzir o impacto da latência do fluxo PIX síncrono atual (cerca de 4 segundos no P95) por meio de aceite assíncrono, fila de processamento e workers escaláveis.

## Visão geral

```
Cliente → pix-api → PostgreSQL + RabbitMQ → pix-worker → Mock da instituição (~2s)
              ↑                                  ↓
         GET /pix/{id}                    COMPLETED / FAILED
```

Documentação complementar:

- [Arquitetura](docs/ARCHITECTURE.md)
- [Decisões técnicas](docs/DECISIONS.md)
- [Guia de testes](docs/TESTING.md)
- [Collection Postman](postman/PIX-Platform.postman_collection.json)

## Requisitos

- Java 17 ou superior
- Maven 3.9 ou superior, ou Docker com Docker Compose
- PostgreSQL 16 e RabbitMQ 3.13, caso as aplicações sejam executadas fora do Compose

## Execução

Sobe Postgres, RabbitMQ, API e worker juntos:

```bash
docker compose up --build
```

Para rodar em segundo plano:

```bash
docker compose up --build -d
```

| Serviço | Endereço |
|---------|----------|
| API | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI JSON | http://localhost:8080/v3/api-docs |
| Worker (health e métricas) | http://localhost:8081 |
| RabbitMQ Management | http://localhost:15672 (usuário e senha: `pix`) |
| PostgreSQL | localhost:5432 (usuário, senha e banco: `pix`) |

Para encerrar:

```bash
docker compose down
```

## Execução alternativa (apps na máquina)

Use este modo se quiser depurar a API/worker no IDE. O Docker sobe **somente** a infraestrutura; as aplicações rodam com Java local.

```bash
docker compose up -d postgres rabbitmq
mvn -B package
java -jar pix-api/target/pix-api-1.0.0-SNAPSHOT.jar
java -jar pix-worker/target/pix-worker-1.0.0-SNAPSHOT.jar
```

## Interfaces HTTP

### Solicitação de PIX

`POST /pix`

```bash
curl -s -X POST http://localhost:8080/pix \
  -H "Content-Type: application/json" \
  -d "{\"transactionId\":\"tx-123456\",\"amount\":150.75,\"pixKey\":\"cliente@email.com\",\"description\":\"Pagamento de fatura\"}"
```

Comportamento esperado:

- Primeira solicitação: HTTP `202 Accepted`, status `PROCESSING`
- Reenvio com o mesmo `transactionId`: HTTP `200 OK`, sem nova publicação na fila

Exemplo de resposta:

```json
{
  "transactionId": "tx-123456",
  "status": "PROCESSING",
  "createdAt": "2026-06-12T15:00:00Z",
  "updatedAt": "2026-06-12T15:00:00Z"
}
```

### Consulta de status

`GET /pix/{transactionId}`

```bash
curl -s http://localhost:8080/pix/tx-123456
```

Status possíveis: `PROCESSING`, `COMPLETED`, `FAILED`.

O mock da instituição possui latência média de aproximadamente 2 segundos e pode falhar temporariamente. Em caso de falha, o worker realiza novas tentativas antes de concluir o processamento.

### Health e métricas

```bash
curl -s http://localhost:8080/actuator/health
curl -s http://localhost:8080/actuator/metrics
curl -s http://localhost:8081/actuator/health
curl -s http://localhost:8081/actuator/metrics/pix.processing.completed
```

## Testes

### Collection Postman (recomendado para avaliação)

1. Importe `postman/PIX-Platform.postman_collection.json`
2. Importe `postman/PIX-Platform.postman_environment.json`
3. Selecione o environment **PIX Platform Local**
4. Execute as pastas na ordem (01 a 06)

Instruções detalhadas: [docs/TESTING.md](docs/TESTING.md)

### Testes automatizados

```bash
mvn -B test
```

## Configuração do mock da instituição

| Variável | Valor padrão | Descrição |
|----------|--------------|-----------|
| `PARTNER_LATENCY_MS` | `2000` | Latência simulada da instituição |
| `PARTNER_FAILURE_RATE` | `0.2` | Probabilidade de falha temporária |
| `PARTNER_MAX_ATTEMPTS` | `3` | Tentativas antes do envio à DLQ |

Para demonstração sem falhas simuladas:

```bash
PARTNER_FAILURE_RATE=0 docker compose up --build
```

## Estrutura dos módulos

| Módulo | Responsabilidade |
|--------|------------------|
| `pix-domain` | Modelo de domínio, repositório e contratos de mensageria |
| `pix-api` | Aceite de solicitações e consulta de status |
| `pix-worker` | Processamento assíncrono, integração simulada, retry e DLQ |

## Premissas

1. O cliente aceita o modelo assíncrono, com consulta de status no MVP.
2. O `transactionId` é informado na requisição e utilizado como chave de idempotência.
3. A instituição financeira mantém latência próxima de 2 segundos e permanece fora do escopo de alteração.
4. No contexto deste teste, o worker assume o papel de processamento antes atribuído ao legado, à stored procedure e ao core.
5. Autenticação, antifraude e conformidade regulatória do PIX não fazem parte da entrega.

Detalhamento das decisões e trade-offs: [docs/DECISIONS.md](docs/DECISIONS.md).
