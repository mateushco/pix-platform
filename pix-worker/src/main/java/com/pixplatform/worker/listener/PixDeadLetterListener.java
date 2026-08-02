package com.pixplatform.worker.listener;

import com.pixplatform.domain.messaging.PixProcessMessage;
import com.pixplatform.domain.messaging.PixQueues;
import com.pixplatform.worker.service.PixProcessingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Component
public class PixDeadLetterListener {

    private static final Logger log = LoggerFactory.getLogger(PixDeadLetterListener.class);

    private final PixProcessingService processingService;

    public PixDeadLetterListener(PixProcessingService processingService) {
        this.processingService = processingService;
    }

    @RabbitListener(queues = PixQueues.DLQ)
    public void onDeadLetter(
            PixProcessMessage message,
            @Header(name = "x-death", required = false) Object xDeath
    ) {
        log.error("Mensagem na DLQ transactionId={} xDeath={}", message.getTransactionId(), xDeath);
        processingService.markFailedAfterExhaustedRetries(
                message.getTransactionId(),
                "Falha após esgotar retries na instituição parceira"
        );
    }
}
