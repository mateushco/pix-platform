package com.pixplatform.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Schema(description = "Solicitação de criação de PIX")
public record CreatePixRequest(
        @Schema(description = "Identificador único da transação (chave de idempotência)", example = "tx-123456")
        @NotBlank @Size(max = 100) String transactionId,

        @Schema(description = "Valor da transferência", example = "150.75")
        @NotNull @DecimalMin(value = "0.01", inclusive = true) BigDecimal amount,

        @Schema(description = "Chave PIX do destinatário", example = "cliente@email.com")
        @NotBlank @Size(max = 255) String pixKey,

        @Schema(description = "Descrição opcional", example = "Pagamento de fatura")
        @Size(max = 500) String description
) {
}
