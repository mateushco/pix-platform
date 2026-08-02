package com.pixplatform.worker.listener;

import com.pixplatform.domain.messaging.PixProcessMessage;
import com.pixplatform.domain.messaging.PixQueues;
import com.pixplatform.worker.service.PixProcessingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class PixProcessListener {

    private static final Logger log = LoggerFactory.getLogger(PixProcessListener.class);

    private final PixProcessingService processingService;

    public PixProcessListener(PixProcessingService processingService) {
        this.processingService = processingService;
    }

    @RabbitListener(queues = PixQueues.QUEUE)
    public void onMessage(PixProcessMessage message) {
        log.info("Mensagem recebida para processamento transactionId={}", message.getTransactionId());
        processingService.process(message.getTransactionId());
    }
}
