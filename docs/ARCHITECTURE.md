# Arquitetura

## Contexto e problema

O fluxo atual de processamento PIX é síncrono de ponta a ponta:

```
API → Stored Procedure → Aplicação legada → Core transacional → Instituição parceira (~2s)
```

O tempo observado é de aproximadamente 4 segundos no P95. A instituição financeira parceira não pode ser alterada e continua apresentando latência semelhante à atual. Portanto, a redução do impacto não depende de acelerar o parceiro, e sim de eliminar o acoplamento que obriga o cliente a aguardar toda a cadeia no mesmo request.

O gargalo arquitetural identificado é o processamento síncrono acoplado à latência externa.

## Solução proposta

A solução separa o aceite da solicitação do processamento efetivo junto à instituição.

```mermaid
flowchart LR
  Client --> PixApi
  PixApi --> Postgres
  PixApi --> RabbitMQ
  RabbitMQ --> PixWorker
  PixWorker --> Postgres
  PixWorker --> PartnerMock
  PixWorker --> DLQ[DeadLetterQueue]
```

| Componente | Tecnologia | Responsabilidade |
|------------|------------|------------------|
| `pix-api` | Spring Boot Web | Validação, persistência inicial, publicação na fila e consulta de status |
| PostgreSQL | Banco relacional | Fonte da verdade do estado da transação |
| RabbitMQ | Broker AMQP | Desacoplamento, buffer de volume e dead-letter |
| `pix-worker` | Spring AMQP | Consumo da fila, integração com o parceiro, retry e atualização de status |
| Mock da instituição | Componente interno | Simulação de latência de cerca de 2 segundos e falhas temporárias |

A API e o worker são serviços com deploy independente. O código de domínio compartilhado permanece no módulo Maven `pix-domain`.

## Fluxo de processamento bem-sucedido

```mermaid
sequenceDiagram
  participant Client
  participant API as pix-api
  participant DB as Postgres
  participant Q as RabbitMQ
  participant W as pix-worker
  participant Bank as PartnerMock

  Client->>API: POST /pix
  API->>DB: INSERT PROCESSING
  API->>Q: publish transactionId
  API-->>Client: 202 PROCESSING

  Client->>API: GET /pix/id
  API-->>Client: PROCESSING

  Q->>W: consume
  W->>Bank: chamada (~2s)
  Bank-->>W: sucesso
  W->>DB: UPDATE COMPLETED

  Client->>API: GET /pix/id
  API-->>Client: COMPLETED
```

O cliente recebe a confirmação de aceite no `POST`, armazena o `transactionId` e consulta o status posteriormente. A notificação por webhook foi considerada evolução e não faz parte do MVP.

## Fluxo de falha temporária e recuperação

O mock da instituição introduz latência e pode gerar falha temporária. O listener do worker realiza novas tentativas com backoff. Se o limite for atingido:

1. A mensagem é rejeitada sem retorno à fila principal.
2. O RabbitMQ encaminha a mensagem para a DLQ.
3. O listener da DLQ atualiza a transação para `FAILED`.

```mermaid
sequenceDiagram
  participant Q as FilaPrincipal
  participant W as Worker
  participant Bank as PartnerMock
  participant DLQ as DLQ
  participant DB as Postgres

  Q->>W: mensagem
  W->>Bank: falha temporária
  Note over W: retry com backoff
  W->>Bank: nova falha
  W-->>DLQ: reject
  DLQ->>W: consumo da DLQ
  W->>DB: UPDATE FAILED
```

## Estados da transação

```
PROCESSING → COMPLETED
     └──────→ FAILED
```

Esses três estados cobrem o ciclo necessário ao enunciado sem introduzir uma máquina de estados mais ampla no MVP.

## Escalabilidade

- A API é stateless e pode ser replicada horizontalmente.
- O worker escala por número de instâncias e por concorrência do listener.
- A fila absorve picos de entrada, pois o `POST` não aguarda a instituição.
- A consulta de status utiliza a chave primária `transaction_id` e permanece eficiente para leitura.

## Observabilidade

A implementação prioriza o necessário para demonstração e para a avaliação do requisito:

- Health e métricas via Spring Actuator (`pix-api` na porta 8080 e `pix-worker` na porta 8081)
- Contadores e timer no worker (`pix.processing.completed`, `failed`, `skipped`, `duration`)
- Logs em formato JSON com `transactionId` no MDC para correlação
- RabbitMQ Management para acompanhamento de profundidade de fila e DLQ

Integrações com Prometheus, Grafana ou tracing distribuído foram deixadas como evolução.

## Recuperação

| Situação | Tratamento |
|----------|------------|
| Falha temporária da instituição | Retry no worker com backoff |
| Esgotamento das tentativas | Encaminhamento à DLQ e status `FAILED` |
| Reenvio do mesmo `transactionId` | Resposta idempotente sem nova publicação |
| Mensagem duplicada na fila | Ignorada se o status já for terminal |
| Falha na publicação | Retry de publish na API; outbox transacional como evolução |
