package com.stranger.payment.ledger.infrastructure.persistence;

import java.math.BigDecimal;
import java.time.Instant;

import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerTransactionStatus;
import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerTransactionType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "ledger_transactions", uniqueConstraints = {
        @UniqueConstraint(name = "uk_ledger_transaction_ref", columnNames = "ledger_transaction_ref"),
        @UniqueConstraint(name = "uk_posting_idempotency_key", columnNames = "posting_idempotency_key")
}, indexes = {
        @Index(name = "idx_ledger_payment_ref", columnList = "payment_ref"),
        @Index(name = "idx_ledger_transaction_status_created", columnList = "status, created_at"),
        @Index(name = "idx_ledger_original_transaction", columnList = "original_transaction_id")
})
public class LedgerTransactionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 64)
    @Column(name = "ledger_transaction_ref", nullable = false, unique = true, length = 64, updatable = false)
    private String ledgerTransactionRef;

    @NotBlank
    @Size(max = 128)
    @Column(name = "posting_idempotency_key", nullable = false, unique = true, length = 128, updatable = false)
    private String postingIdempotencyKey;

    @NotBlank
    @Size(max = 64)
    @Column(name = "payment_ref", nullable = false, length = 64)
    private String paymentRef;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false, length = 40)
    private LedgerTransactionType transactionType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private LedgerTransactionStatus status;

    @DecimalMin("0.01")
    @Column(name = "amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Pattern(regexp = "^[A-Z]{3}$")
    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Size(max = 255)
    @Column(name = "description", length = 255)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "original_transaction_id", foreignKey = @ForeignKey(name = "fk_ledger_original_transaction"))
    private LedgerTransactionEntity originalTransaction;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "posted_at")
    private Instant postedAt;

    @Column(name = "failed_at")
    private Instant failedAt;

    @Version
    private Long version;

    protected LedgerTransactionEntity() {
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();

        if (this.status == null) {
            this.status = LedgerTransactionStatus.PENDING;
        }
    }

    @PreUpdate
    public void validateUpdate() {

        if (this.status == LedgerTransactionStatus.POSTED) {
            throw new IllegalStateException(
                    "Posted ledger transaction cannot be modified");
        }
    }

    public static LedgerTransactionEntity create(
            String transactionRef,
            String idempotencyKey,
            String paymentRef,
            LedgerTransactionType transactionType,
            BigDecimal amount,
            String currency,
            String description,
            LedgerTransactionEntity originalTransaction) {

        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Transaction amount must be positive");
        }

        if (transactionRef == null || transactionRef.isBlank()
                || idempotencyKey == null || idempotencyKey.isBlank()
                || paymentRef == null || paymentRef.isBlank()) {
            throw new IllegalArgumentException(
                    "Transaction references are required");
        }

        if (transactionType == null
                || currency == null
                || !currency.matches("^[A-Z]{3}$")) {
            throw new IllegalArgumentException(
                    "Invalid transaction type or currency");
        }

        if (transactionType == LedgerTransactionType.WALLET_TRANSFER
                && originalTransaction != null) {
            throw new IllegalArgumentException(
                    "Wallet transfer cannot reference an original transaction");
        }

        if ((transactionType == LedgerTransactionType.PAYMENT_REFUND
                || transactionType == LedgerTransactionType.PAYMENT_REVERSAL)
                && originalTransaction == null) {
            throw new IllegalArgumentException(
                    "Refund or reversal must reference an original transaction");
        }

        LedgerTransactionEntity transaction = new LedgerTransactionEntity();

        transaction.ledgerTransactionRef = transactionRef;
        transaction.postingIdempotencyKey = idempotencyKey;
        transaction.paymentRef = paymentRef;
        transaction.transactionType = transactionType;
        transaction.amount = amount;
        transaction.currency = currency;
        transaction.description = description;
        transaction.originalTransaction = originalTransaction;
        transaction.status = LedgerTransactionStatus.PENDING;

        return transaction;
    }

    public void markPosted() {
        if (this.status != LedgerTransactionStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending transactions can be posted");
        }

        this.status = LedgerTransactionStatus.POSTED;
        this.postedAt = Instant.now();
    }

    public void markFailed() {
        if (this.status != LedgerTransactionStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending transactions can be failed");
        }

        this.status = LedgerTransactionStatus.FAILED;
        this.failedAt = Instant.now();
    }

    public void markReversed() {
        if (this.status != LedgerTransactionStatus.POSTED) {
            throw new IllegalStateException(
                    "Only posted transactions can be reversed");
        }

        this.status = LedgerTransactionStatus.REVERSED;
    }

    public Long getId() {
        return id;
    }

    public String getLedgerTransactionRef() {
        return ledgerTransactionRef;
    }

    public String getPostingIdempotencyKey() {
        return postingIdempotencyKey;
    }

    public String getPaymentRef() {
        return paymentRef;
    }

    public LedgerTransactionType getTransactionType() {
        return transactionType;
    }

    public LedgerTransactionStatus getStatus() {
        return status;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public LedgerTransactionEntity getOriginalTransaction() {
        return originalTransaction;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getPostedAt() {
        return postedAt;
    }

    public Instant getFailedAt() {
        return failedAt;
    }
}
