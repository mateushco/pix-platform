package com.pixplatform.worker.service;

import com.pixplatform.domain.model.PixTransaction;
import com.pixplatform.domain.repository.PixTransactionRepository;
import com.pixplatform.worker.partner.PartnerInstitutionClient;
import com.pixplatform.worker.partner.PartnerTemporaryException;
import com.pixplatform.worker.partner.PartnerTransferResult;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PixProcessingService {

    private static final Logger log = LoggerFactory.getLogger(PixProcessingService.class);

    private final PixTransactionRepository repository;
    private final PartnerInstitutionClient partnerClient;
    private final Counter completedCounter;
    private final Counter failedCounter;
    private final Counter skippedCounter;
    private final Timer processingTimer;

    public PixProcessingService(
            PixTransactionRepository repository,
            PartnerInstitutionClient partnerClient,
            MeterRegistry meterRegistry
    ) {
        this.repository = repository;
        this.partnerClient = partnerClient;
        this.completedCounter = meterRegistry.counter("pix.processing.completed");
        this.failedCounter = meterRegistry.counter("pix.processing.failed");
        this.skippedCounter = meterRegistry.counter("pix.processing.skipped");
        this.processingTimer = meterRegistry.timer("pix.processing.duration");
    }

    @Transactional
    public void process(String transactionId) {
        MDC.put("transactionId", transactionId);
        Timer.Sample sample = Timer.start();
        try {
            doProcess(transactionId);
        } finally {
            sample.stop(processingTimer);
            MDC.remove("transactionId");
        }
    }

    private void doProcess(String transactionId) {
        PixTransaction transaction = repository.findById(transactionId)
                .orElseThrow(() -> new IllegalStateException("Transação não encontrada: " + transactionId));

        if (transaction.isTerminal()) {
            log.info("Transação já em estado terminal status={}; ignorando (idempotência)",
                    transaction.getStatus());
            skippedCounter.increment();
            return;
        }

        try {
            PartnerTransferResult result = partnerClient.transfer(transaction);
            if (result.success()) {
                transaction.markCompleted();
                repository.save(transaction);
                completedCounter.increment();
                log.info("PIX concluído transactionId={} partnerRef={}",
                        transactionId, result.partnerReference());
            } else {
                throw new PartnerTemporaryException(result.message());
            }
        } catch (PartnerTemporaryException ex) {
            log.warn("Falha temporária no processamento transactionId={}; será retentado",
                    transactionId);
            throw ex;
        }
    }

    @Transactional
    public void markFailedAfterExhaustedRetries(String transactionId, String reason) {
        MDC.put("transactionId", transactionId);
        try {
            repository.findById(transactionId).ifPresent(tx -> {
                if (!tx.isTerminal()) {
                    tx.markFailed(reason);
                    repository.save(tx);
                    failedCounter.increment();
                    log.error("PIX marcado como FAILED após esgotar retries transactionId={} reason={}",
                            transactionId, reason);
                }
            });
        } finally {
            MDC.remove("transactionId");
        }
    }
}
