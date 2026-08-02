package com.pixplatform.api.service;

import com.pixplatform.api.dto.CreatePixRequest;
import com.pixplatform.api.dto.PixTransactionResponse;
import com.pixplatform.domain.messaging.PixProcessMessage;
import com.pixplatform.domain.messaging.PixQueues;
import com.pixplatform.domain.model.PixTransaction;
import com.pixplatform.domain.repository.PixTransactionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PixService {

    private static final Logger log = LoggerFactory.getLogger(PixService.class);

    private final PixTransactionRepository repository;
    private final RabbitTemplate rabbitTemplate;

    public PixService(PixTransactionRepository repository, RabbitTemplate rabbitTemplate) {
        this.repository = repository;
        this.rabbitTemplate = rabbitTemplate;
    }

    public CreateResult create(CreatePixRequest request) {
        MDC.put("transactionId", request.transactionId());
        try {
            return doCreate(request);
        } finally {
            MDC.remove("transactionId");
        }
    }

    private CreateResult doCreate(CreatePixRequest request) {
        var existing = repository.findById(request.transactionId());
        if (existing.isPresent()) {
            log.info("Idempotent replay for transactionId={}", request.transactionId());
            return CreateResult.replay(PixTransactionResponse.from(existing.get()));
        }

        PixTransaction transaction = new PixTransaction(
                request.transactionId(),
                request.amount(),
                request.pixKey(),
                request.description()
        );

        try {
            repository.saveAndFlush(transaction);
        } catch (DataIntegrityViolationException ex) {
            PixTransaction concurrent = repository.findById(request.transactionId())
                    .orElseThrow(() -> ex);
            log.info("Concurrent duplicate detected for transactionId={}", request.transactionId());
            return CreateResult.replay(PixTransactionResponse.from(concurrent));
        }

        publishWithRetry(request.transactionId());
        log.info("PIX accepted transactionId={} amount={}", request.transactionId(), request.amount());
        return CreateResult.created(PixTransactionResponse.from(transaction));
    }

    @Transactional(readOnly = true)
    public PixTransactionResponse findById(String transactionId) {
        return repository.findById(transactionId)
                .map(PixTransactionResponse::from)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Transação não encontrada: " + transactionId
                ));
    }

    private void publishWithRetry(String transactionId) {
        int attempts = 0;
        RuntimeException last = null;
        while (attempts < 3) {
            attempts++;
            try {
                rabbitTemplate.convertAndSend(
                        PixQueues.EXCHANGE,
                        PixQueues.ROUTING_KEY,
                        new PixProcessMessage(transactionId)
                );
                return;
            } catch (RuntimeException ex) {
                last = ex;
                log.warn("Falha ao publicar mensagem attempt={} transactionId={}", attempts, transactionId, ex);
                try {
                    Thread.sleep(100L * attempts);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("Interrompido ao republicar mensagem", ie);
                }
            }
        }
        throw new IllegalStateException("Não foi possível enfileirar a transação após retries", last);
    }

    public record CreateResult(PixTransactionResponse body, boolean created) {
        public static CreateResult created(PixTransactionResponse body) {
            return new CreateResult(body, true);
        }

        public static CreateResult replay(PixTransactionResponse body) {
            return new CreateResult(body, false);
        }
    }
}
