package com.pixplatform.api.controller;

import com.pixplatform.api.dto.CreatePixRequest;
import com.pixplatform.api.dto.ErrorResponse;
import com.pixplatform.api.dto.PixTransactionResponse;
import com.pixplatform.api.service.PixService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/pix")
@Tag(name = "PIX", description = "Aceite e consulta de transações PIX")
public class PixController {

    private final PixService pixService;

    public PixController(PixService pixService) {
        this.pixService = pixService;
    }

    @PostMapping
    @Operation(
            summary = "Solicitar PIX",
            description = "Persiste a transação como PROCESSING, publica na fila e retorna rapidamente. "
                    + "Reenvio com o mesmo transactionId é idempotente (HTTP 200, sem republicar)."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "202",
                    description = "Transação aceita para processamento",
                    content = @Content(schema = @Schema(implementation = PixTransactionResponse.class))
            ),
            @ApiResponse(
                    responseCode = "200",
                    description = "Replay idempotente: transactionId já existente",
                    content = @Content(schema = @Schema(implementation = PixTransactionResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Payload inválido",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))
            )
    })
    public ResponseEntity<PixTransactionResponse> create(@Valid @RequestBody CreatePixRequest request) {
        PixService.CreateResult result = pixService.create(request);
        HttpStatus status = result.created() ? HttpStatus.ACCEPTED : HttpStatus.OK;
        return ResponseEntity.status(status).body(result.body());
    }

    @GetMapping("/{transactionId}")
    @Operation(
            summary = "Consultar status do PIX",
            description = "Retorna o status atual da transação: PROCESSING, COMPLETED ou FAILED."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Transação encontrada",
                    content = @Content(schema = @Schema(implementation = PixTransactionResponse.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Transação não encontrada",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))
            )
    })
    public PixTransactionResponse get(@PathVariable String transactionId) {
        return pixService.findById(transactionId);
    }
}
