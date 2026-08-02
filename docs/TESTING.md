# Guia de testes

Este guia resume como validar a solução de ponta a ponta com a collection Postman.

## Pré-requisito

```bash
docker compose up --build
```

Aguarde API (`8080`) e worker (`8081`) responderem health.

Documentação interativa da API: http://localhost:8080/swagger-ui.html

## Artefatos de teste

| Arquivo | Uso |
|---------|-----|
| [postman/PIX-Platform.postman_collection.json](../postman/PIX-Platform.postman_collection.json) | Collection Postman/Insomnia |
| [postman/PIX-Platform.postman_environment.json](../postman/PIX-Platform.postman_environment.json) | Environment local |

## Importar no Postman

1. Import → selecionar `postman/PIX-Platform.postman_collection.json`
2. Import → selecionar `postman/PIX-Platform.postman_environment.json`
3. Selecionar o environment **PIX Platform Local**
4. Rodar a pasta **01 - Health**
5. Rodar a pasta **02 - Fluxo completo PIX** (Collection Runner recomendado para o poll)
6. Rodar **03**, **04**, **05** e **06**

## O que cada pasta cobre

| Pasta | Objetivo | Resultado esperado |
|-------|----------|--------------------|
| 01 Health | Serviços no ar | `UP` na API e no worker |
| 02 Fluxo completo | Aceite assíncrono | `202` + `PROCESSING`, depois `COMPLETED` ou `FAILED` |
| 03 Idempotência | Mesmo `transactionId` | segundo POST retorna `200` |
| 04 Erros | Validação e 404 | `400` e `404` |
| 05 Métricas API | Actuator da API | lista e métricas HTTP/JVM |
| 06 Métricas Worker | Contadores de processamento | `completed`, `failed`, `skipped`, `duration` |

## Interpretação rápida das métricas do worker

- `pix.processing.completed`: PIX finalizados com sucesso
- `pix.processing.failed`: PIX marcados após esgotar retries (DLQ)
- `pix.processing.skipped`: mensagens ignoradas por status já terminal
- `pix.processing.duration`: tempo de processamento (COUNT, TOTAL_TIME, MAX). Média aproximada = TOTAL_TIME / COUNT (~2s por causa do mock)

## RabbitMQ Management

URL: http://localhost:15672  
Usuário e senha: `pix` / `pix`

Filas úteis:

- `pix.process.queue`: fila principal
- `pix.process.dlq`: mensagens que esgotaram tentativas

## Testes automatizados do código

```bash
mvn -B test
```

Cobertura atual: regras da entity e idempotência/publicação do `PixService`.

## Observações conhecidas (MVP)

1. Se o publish na fila falhar após o insert, a transação pode permanecer `PROCESSING` até intervenção/evolução com outbox.
2. O mock pode falhar ~20% das vezes (`PARTNER_FAILURE_RATE`). Retry cobre a maior parte; falhas persistentes vão para DLQ/`FAILED`.
3. Para demo estável: `PARTNER_FAILURE_RATE=0 docker compose up --build`.
