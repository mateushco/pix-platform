package com.pixplatform.api.service;

import com.pixplatform.api.dto.CreatePixRequest;
import com.pixplatform.domain.messaging.PixQueues;
import com.pixplatform.domain.model.PixStatus;
import com.pixplatform.domain.model.PixTransaction;
import com.pixplatform.domain.repository.PixTransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PixServiceTest {

    @Mock
    private PixTransactionRepository repository;

    @Mock
    private RabbitTemplate rabbitTemplate;

    private PixService service;

    @BeforeEach
    void setUp() {
        service = new PixService(repository, rabbitTemplate);
    }

    @Test
    void createPersistsAndPublishes() {
        when(repository.findById("tx-new")).thenReturn(Optional.empty());
        when(repository.saveAndFlush(any(PixTransaction.class))).thenAnswer(inv -> inv.getArgument(0));

        CreatePixRequest request = new CreatePixRequest(
                "tx-new", new BigDecimal("150.75"), "cliente@email.com", "Pagamento"
        );

        PixService.CreateResult result = service.create(request);

        assertTrue(result.created());
        assertEquals(PixStatus.PROCESSING, result.body().status());
        verify(rabbitTemplate).convertAndSend(
                eq(PixQueues.EXCHANGE),
                eq(PixQueues.ROUTING_KEY),
                any(Object.class)
        );
    }

    @Test
    void createIsIdempotentOnReplay() {
        PixTransaction existing = new PixTransaction(
                "tx-dup", new BigDecimal("10.00"), "a@b.com", "x"
        );
        when(repository.findById("tx-dup")).thenReturn(Optional.of(existing));

        CreatePixRequest request = new CreatePixRequest(
                "tx-dup", new BigDecimal("10.00"), "a@b.com", "x"
        );

        PixService.CreateResult result = service.create(request);

        assertFalse(result.created());
        assertEquals("tx-dup", result.body().transactionId());
        verify(repository, never()).saveAndFlush(any());
        verify(rabbitTemplate, never()).convertAndSend(any(String.class), any(String.class), any(Object.class));
    }
}
