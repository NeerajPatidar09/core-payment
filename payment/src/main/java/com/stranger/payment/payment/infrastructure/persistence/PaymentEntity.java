package com.stranger.payment.payment.infrastructure.persistence;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.stranger.payment.payment.infrastructure.persistence.enums.PaymentStatus;
import com.stranger.payment.payment.infrastructure.persistence.enums.PaymentType;

@Entity
@Table(
    name = "payments",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_payments_payment_ref",
            columnNames = "payment_ref"
        ),
        @UniqueConstraint(
            name = "uk_payments_customer_idempotency",
            columnNames = {"customer_ref", "idempotency_key"}
        )
    },
    indexes = {
        @Index(name = "idx_payments_customer_created",
               columnList = "customer_ref, created_at"),
        @Index(name = "idx_payments_status_created",
               columnList = "status, created_at")
    }
)
public class PaymentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "payment_ref", nullable = false,
            unique = true, length = 64, updatable = false)
    private String paymentRef;

    @Column(name = "idempotency_key", nullable = false,
            length = 128, updatable = false)
    private String idempotencyKey;

    @Column(name = "request_fingerprint", nullable = false,
            length = 64, updatable = false)
    private String requestFingerprint;

    @Column(name = "customer_ref", nullable = false,
            length = 64, updatable = false)
    private String customerRef;

    @Column(name = "sender_wallet_ref", nullable = false,
            length = 64, updatable = false)
    private String senderWalletRef;

    @Column(name = "receiver_wallet_ref", length = 64,
            updatable = false)
    private String receiverWalletRef;

    @Column(name = "amount", nullable = false,
            precision = 19, scale = 2, updatable = false)
    private BigDecimal amount;

    @Column(name = "currency", nullable = false,
            length = 3, updatable = false)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_type", nullable = false,
            length = 30, updatable = false)
    private PaymentType paymentType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private PaymentStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PaymentEntity() {
    }

    public static PaymentEntity create(
            String idempotencyKey,
            String requestFingerprint,
            String customerRef,
            String senderWalletRef,
            String receiverWalletRef,
            BigDecimal amount,
            String currency,
            PaymentType paymentType) {

        if (idempotencyKey == null || idempotencyKey.isBlank()
                || idempotencyKey.length() > 128) {
            throw new IllegalArgumentException("Invalid idempotency key");
        }

        if (requestFingerprint == null
                || !requestFingerprint.matches("[a-fA-F0-9]{64}")) {
            throw new IllegalArgumentException("Invalid request fingerprint");
        }

        if (customerRef == null || customerRef.isBlank()
                || senderWalletRef == null || senderWalletRef.isBlank()) {
            throw new IllegalArgumentException("Customer and sender wallet are required");
        }

        if (receiverWalletRef == null || receiverWalletRef.isBlank()) {
            throw new IllegalArgumentException("Receiver wallet is required");
        }

        if (senderWalletRef.equals(receiverWalletRef)) {
            throw new IllegalArgumentException(
                "Sender and receiver wallets must be different"
            );
        }

        if (amount == null || amount.signum() <= 0
                || amount.scale() > 2
                || amount.precision() > 19) {
            throw new IllegalArgumentException("Invalid payment amount");
        }

        if (currency == null || !currency.matches("[A-Z]{3}")) {
            throw new IllegalArgumentException("Invalid currency");
        }

        if (paymentType == null) {
            throw new IllegalArgumentException("Payment type is required");
        }

        PaymentEntity payment = new PaymentEntity();
        payment.paymentRef = "PAY-" + UUID.randomUUID();
        payment.idempotencyKey = idempotencyKey;
        payment.requestFingerprint = requestFingerprint;
        payment.customerRef = customerRef;
        payment.senderWalletRef = senderWalletRef;
        payment.receiverWalletRef = receiverWalletRef;
        payment.amount = amount;
        payment.currency = currency;
        payment.paymentType = paymentType;
        payment.status = PaymentStatus.CREATED;

        return payment;
    }

    public void transitionTo(PaymentStatus nextStatus) {
        if (nextStatus == null) {
            throw new IllegalArgumentException("Next status is required");
        }

        boolean allowed = switch (this.status) {
            case CREATED -> nextStatus == PaymentStatus.RESERVED
                    || nextStatus == PaymentStatus.FAILED
                    || nextStatus == PaymentStatus.CANCELLED;

            case RESERVED -> nextStatus == PaymentStatus.PROCESSING
                    || nextStatus == PaymentStatus.FAILED
                    || nextStatus == PaymentStatus.CANCELLED
                    || nextStatus == PaymentStatus.REQUIRES_REVIEW;

            case PROCESSING -> nextStatus == PaymentStatus.COMPLETED
                    || nextStatus == PaymentStatus.FAILED
                    || nextStatus == PaymentStatus.REQUIRES_REVIEW;

            case REQUIRES_REVIEW -> nextStatus == PaymentStatus.COMPLETED
                    || nextStatus == PaymentStatus.FAILED;

            case COMPLETED, FAILED, CANCELLED -> false;
        };

        if (!allowed) {
            throw new IllegalStateException(
                "Invalid payment transition: " + status + " -> " + nextStatus
            );
        }

        this.status = nextStatus;
        this.updatedAt = Instant.now();
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    public Long getId() {
        return id;
    }

    public String getPaymentRef() {
        return paymentRef;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public String getRequestFingerprint() {
        return requestFingerprint;
    }

    public String getCustomerRef() {
        return customerRef;
    }

    public String getSenderWalletRef() {
        return senderWalletRef;
    }

    public String getReceiverWalletRef() {
        return receiverWalletRef;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public PaymentType getPaymentType() {
        return paymentType;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
