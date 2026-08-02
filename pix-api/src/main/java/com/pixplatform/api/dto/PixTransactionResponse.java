package com.pixplatform.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.pixplatform.domain.model.PixStatus;
import com.pixplatform.domain.model.PixTransaction;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Status atual de uma transação PIX")
public record PixTransactionResponse(
        @Schema(example = "tx-123456") String transactionId,
        @Schema(example = "PROCESSING") PixStatus status,
        @Schema(example = "2026-06-12T15:00:00Z") Instant createdAt,
        @Schema(example = "2026-06-12T15:00:02Z") Instant updatedAt,
        @Schema(description = "Preenchido quando status = FAILED", example = "Falha após esgotar retries na instituição parceira")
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
