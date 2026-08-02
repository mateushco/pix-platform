package com.pixplatform.domain.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PixTransactionTest {

    @Test
    void startsAsProcessing() {
        PixTransaction tx = new PixTransaction("tx-1", new BigDecimal("10.00"), "a@b.com", "desc");
        assertEquals(PixStatus.PROCESSING, tx.getStatus());
        assertFalse(tx.isTerminal());
    }

    @Test
    void markCompletedMakesTerminal() {
        PixTransaction tx = new PixTransaction("tx-1", new BigDecimal("10.00"), "a@b.com", null);
        tx.markCompleted();
        assertEquals(PixStatus.COMPLETED, tx.getStatus());
        assertTrue(tx.isTerminal());
    }

    @Test
    void markFailedStoresReason() {
        PixTransaction tx = new PixTransaction("tx-1", new BigDecimal("10.00"), "a@b.com", null);
        tx.markFailed("timeout");
        assertEquals(PixStatus.FAILED, tx.getStatus());
        assertEquals("timeout", tx.getFailureReason());
        assertTrue(tx.isTerminal());
    }
}
