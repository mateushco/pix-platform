package com.pixplatform.api.controller;

import com.pixplatform.api.dto.CreatePixRequest;
import com.pixplatform.api.dto.PixTransactionResponse;
import com.pixplatform.api.service.PixService;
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
public class PixController {

    private final PixService pixService;

    public PixController(PixService pixService) {
        this.pixService = pixService;
    }

    @PostMapping
    public ResponseEntity<PixTransactionResponse> create(@Valid @RequestBody CreatePixRequest request) {
        PixService.CreateResult result = pixService.create(request);
        HttpStatus status = result.created() ? HttpStatus.ACCEPTED : HttpStatus.OK;
        return ResponseEntity.status(status).body(result.body());
    }

    @GetMapping("/{transactionId}")
    public PixTransactionResponse get(@PathVariable String transactionId) {
        return pixService.findById(transactionId);
    }
}
