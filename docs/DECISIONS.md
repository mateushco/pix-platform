# Decisões técnicas

Este documento registra as principais decisões da solução, os trade-offs considerados e as premissas adotadas quando o enunciado não especificava todos os detalhes.

## Identificação do gargalo

O fluxo legado é síncrono:

`API → Stored Procedure → legado → core → instituição (~2s)`

A instituição responde em cerca de 2 segundos e não pode ser alterada. O P95 próximo de 4 segundos resulta do cliente aguardar toda a cadeia no mesmo request.

A conclusão foi que a melhoria relevante não está em acelerar o parceiro, e sim em desacoplar o aceite do processamento. Com isso, a latência externa deixa de integrar o caminho crítico da API e a plataforma passa a comportar crescimento de volume com mais previsibilidade.

## Aceite assíncrono

A operação `POST /pix` persiste a transação com status `PROCESSING`, publica a mensagem na fila e retorna `202 Accepted`. O resultado final é obtido por `GET /pix/{transactionId}`.

Benefícios:

- Redução do tempo de resposta da API
- Aumento de throughput
- Absorção de picos pela fila

Custo aceito:

- Consistência eventual do status final em relação ao momento do aceite
- Necessidade de consulta (ou, futuramente, de webhook)

A manutenção do modelo síncrono com timeout maior foi descartada no MVP por não resolver escala nem resiliência de forma adequada.

## RabbitMQ em substituição a Kafka no MVP

A necessidade imediata era uma fila de trabalho com suporte a retry e dead-letter. O RabbitMQ atende esse caso de uso e simplifica a execução local via Docker Compose.

O Kafka permanece como evolução para cenários de volume elevado, retenção prolongada, replay em massa ou múltiplos consumidores por partição. No escopo atual, a complexidade operacional adicional não se justificava.

## Idempotência

A chave de idempotência é o `transactionId`, persistido como chave primária.

- Reenvio do mesmo `POST` retorna o registro existente com HTTP `200` e não republica a mensagem
- Concorrência entre requests duplicados é tratada pela constraint de unicidade e pelo tratamento da violação
- No worker, mensagens relativas a transações já terminalizadas são ignoradas

A premissa adotada é que o cliente ou o gateway consegue fornecer um identificador estável. O próprio enunciado já apresenta `transactionId` no payload.

## Transactional outbox fora do MVP

Existe o risco de a transação ser gravada no banco e a publicação na fila falhar em seguida.

No MVP, a API realiza retry simples de publicação. Essa mitigação cobre falhas transitórias do broker. O padrão transactional outbox, associado a um processo de reconciliação de registros em `PROCESSING` sem mensagem correspondente, foi registrado como evolução para não ampliar desnecessariamente o escopo da entrega.

## Consulta de status por polling

O MVP utiliza `GET /pix/{id}`. A notificação por webhook reduziria a carga de consultas e melhoraria a experiência do consumidor da API, mas foi postergada para manter o entregável objetivo.

## Mock da instituição financeira

O enunciado autoriza a simulação de integrações. O mock reproduz latência próxima de 2 segundos e falhas temporárias configuráveis por variáveis de ambiente. Com isso, é possível demonstrar retry e DLQ sem depender de um ambiente externo.

## Organização em módulos

A estrutura Maven foi dividida em:

- `pix-api` e `pix-worker`, com deploy independente
- `pix-domain`, como biblioteca compartilhada (shared kernel) contendo entidade, repositório e contratos de mensageria

A separação deixa explícito que aceite e processamento podem escalar de forma distinta.

## Observabilidade, falhas temporárias, recuperação e crescimento

### Observabilidade e monitoramento

- Spring Actuator com health e metrics na API e no worker
- Métricas de processamento no worker
- Logs estruturados com correlação por `transactionId`
- Acompanhamento operacional da fila e da DLQ no RabbitMQ Management

A cobertura atende ao requisito do teste. Camadas adicionais de APM e dashboards foram consideradas fora do MVP.

### Falhas temporárias

O worker aplica retry com backoff no listener. Após o esgotamento das tentativas, a mensagem é encaminhada à DLQ e a transação é marcada como `FAILED`. A API possui retry próprio apenas para a publicação na fila, problema distinto da chamada à instituição.

### Recuperação

A idempotência evita efeitos duplicados. Mensagens na DLQ permitem identificação de falhas definitivas. Estratégias mais avançadas de reprocessamento automático podem ser adicionadas em ambiente produtivo.

### Crescimento futuro

1. Aumento de réplicas do worker e ajuste de concorrência do listener
2. Introdução de transactional outbox e reconciler
3. Webhook de conclusão de status
4. Avaliação de Kafka, se volume, retenção e auditoria justificarem
5. Circuit breaker na integração com o parceiro
6. Particionamento do banco, se a persistência se tornar gargalo
7. Autenticação, rate limit e antifraude, fora do escopo atual

## Premissas adotadas

1. O cliente aceita o modelo assíncrono com consulta de status no MVP.
2. O `transactionId` informado na requisição é a chave de idempotência.
3. A instituição financeira permanece com latência próxima de 2 segundos e fora do controle da solução.
4. No escopo deste teste, o worker substitui o papel de processamento do legado, da stored procedure e do core.
5. Autenticação, antifraude e conformidade Bacen não fazem parte da entrega.
6. Componentes de infraestrutura produtiva podem ser simplificados. O Docker Compose é suficiente para demonstração e validação local.

Alterações nessas premissas não invalidam a arquitetura base. Elas mudariam principalmente o grau de rigor em outbox, autenticação e contrato com o parceiro.
