package com.pixplatform.api.dto;

import com.pixplatform.domain.model.PixStatus;
import com.pixplatform.domain.model.PixTransaction;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record PixTransactionResponse(
        String transactionId,
        PixStatus status,
        Instant createdAt,
        Instant updatedAt,
        String failureReason
) {
    public static PixTransactionResponse from(PixTransaction tx) {
        return new PixTransactionResponse(
                tx.getTransactionId(),
                tx.getStatus(),
                tx.getCreatedAt(),
                tx.getUpdatedAt(),
                tx.getFailureReason()
        );
    }
}
