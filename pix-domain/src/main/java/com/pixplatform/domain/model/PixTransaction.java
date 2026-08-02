package com.pixplatform.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "pix_transactions")
public class PixTransaction {

    @Id
    @Column(name = "transaction_id", nullable = false, length = 100)
    private String transactionId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "pix_key", nullable = false, length = 255)
    private String pixKey;

    @Column(length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PixStatus status;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    private Long version;

    protected PixTransaction() {
    }

    public PixTransaction(String transactionId, BigDecimal amount, String pixKey, String description) {
        Instant now = Instant.now();
        this.transactionId = transactionId;
        this.amount = amount;
        this.pixKey = pixKey;
        this.description = description;
        this.status = PixStatus.PROCESSING;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void markCompleted() {
        this.status = PixStatus.COMPLETED;
        this.failureReason = null;
        this.updatedAt = Instant.now();
    }

    public void markFailed(String reason) {
        this.status = PixStatus.FAILED;
        this.failureReason = reason;
        this.updatedAt = Instant.now();
    }

    public boolean isTerminal() {
        return status == PixStatus.COMPLETED || status == PixStatus.FAILED;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getPixKey() {
        return pixKey;
    }

    public String getDescription() {
        return description;
    }

    public PixStatus getStatus() {
        return status;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Long getVersion() {
        return version;
    }
}
