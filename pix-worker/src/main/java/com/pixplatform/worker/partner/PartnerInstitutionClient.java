package com.pixplatform.worker.partner;

import com.pixplatform.domain.model.PixTransaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Simula a instituição financeira parceira com latência ~2s e falhas temporárias.
 * Premissa do teste: a instituição não pode ser alterada e mantém latência semelhante.
 */
@Service
public class PartnerInstitutionClient {

    private static final Logger log = LoggerFactory.getLogger(PartnerInstitutionClient.class);

    private final long latencyMs;
    private final double failureRate;

    public PartnerInstitutionClient(
            @Value("${partner.latency-ms:2000}") long latencyMs,
            @Value("${partner.failure-rate:0.2}") double failureRate
    ) {
        this.latencyMs = latencyMs;
        this.failureRate = failureRate;
    }

    public PartnerTransferResult transfer(PixTransaction transaction) {
        log.info("Chamando instituição parceira transactionId={} latencyMs={}",
                transaction.getTransactionId(), latencyMs);

        sleep(latencyMs);

        if (ThreadLocalRandom.current().nextDouble() < failureRate) {
            log.warn("Falha temporária simulada pela instituição transactionId={}",
                    transaction.getTransactionId());
            throw new PartnerTemporaryException(
                    "Instituição parceira indisponível temporariamente (timeout/5xx simulado)"
            );
        }

        String reference = "PRT-" + UUID.randomUUID();
        log.info("Instituição aceitou transferência transactionId={} partnerRef={}",
                transaction.getTransactionId(), reference);
        return PartnerTransferResult.ok(reference);
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new PartnerTemporaryException("Chamada à instituição interrompida");
        }
    }
}
