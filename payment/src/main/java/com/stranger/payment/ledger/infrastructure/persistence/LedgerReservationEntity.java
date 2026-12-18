package com.stranger.payment.ledger.infrastructure.persistence;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerReservationStatus;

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

@Entity
@Table(name = "ledger_reservations", uniqueConstraints = {
        @UniqueConstraint(name = "uk_reservation_ref", columnNames = "reservation_ref"),
        @UniqueConstraint(name = "uk_reservation_idempotency", columnNames = "idempotency_key")
}, indexes = {
        @Index(name = "idx_reservation_account_status", columnList = "ledger_account_id, status"),
        @Index(name = "idx_reservation_payment_ref", columnList = "payment_ref"),
        @Index(name = "idx_reservation_expiry", columnList = "status, expires_at")
})
public class LedgerReservationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reservation_ref", nullable = false, length = 64, updatable = false)
    private String reservationRef;

    @Column(name = "idempotency_key", nullable = false, length = 128, updatable = false)
    private String idempotencyKey;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ledger_account_id", nullable = false, foreignKey = @ForeignKey(name = "fk_reservation_ledger_account"))
    private LedgerAccountEntity ledgerAccount;

    @Column(name = "payment_ref", nullable = false, length = 64)
    private String paymentRef;

    @Column(name = "amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private LedgerReservationStatus status;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "consumed_at")
    private Instant consumedAt;

    @Column(name = "released_at")
    private Instant releasedAt;

    protected LedgerReservationEntity() {
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;

        if (this.status == null) {
            this.status = LedgerReservationStatus.ACTIVE;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    

    public static LedgerReservationEntity create(
            String reservationRef,
            String idempotencyKey,
            LedgerAccountEntity ledgerAccount,
            String paymentRef,
            BigDecimal amount,
            String currency,
            Instant expiresAt) {

        if (reservationRef == null || reservationRef.isBlank()
                || idempotencyKey == null || idempotencyKey.isBlank()
                || paymentRef == null || paymentRef.isBlank()) {
            throw new IllegalArgumentException(
                    "Reservation references are required");
        }

        Objects.requireNonNull(
                ledgerAccount,
                "Ledger account is required");

        if (amount == null
                || amount.signum() <= 0
                || amount.scale() > 2) {
            throw new IllegalArgumentException(
                    "Reservation amount must be positive with at most 2 decimals");
        }

        if (currency == null
                || !currency.matches("^[A-Z]{3}$")
                || !currency.equals(ledgerAccount.getCurrency())) {
            throw new IllegalArgumentException(
                    "Invalid or mismatched reservation currency");
        }

        if (expiresAt == null
                || !expiresAt.isAfter(Instant.now())) {
            throw new IllegalArgumentException(
                    "Reservation expiry must be in the future");
        }

        if (ledgerAccount
                .getStatus() != com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerAccountStatus.ACTIVE
                || ledgerAccount
                        .getAccountType() != com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerAccountType.CUSTOMER_WALLET) {
            throw new IllegalArgumentException(
                    "Only active customer wallet accounts can be reserved");
        }

        LedgerReservationEntity reservation = new LedgerReservationEntity();

        reservation.reservationRef = reservationRef;
        reservation.idempotencyKey = idempotencyKey;
        reservation.ledgerAccount = ledgerAccount;
        reservation.paymentRef = paymentRef;
        reservation.amount = amount;
        reservation.currency = currency;
        reservation.expiresAt = expiresAt;
        reservation.status = LedgerReservationStatus.ACTIVE;

        return reservation;
    }

    // public void consume() {
    //     ensureActive();
    //     this.status = LedgerReservationStatus.CONSUMED;
    //     this.consumedAt = Instant.now();
    // }

    // public void release() {
    //     ensureActive();
    //     this.status = LedgerReservationStatus.RELEASED;
    //     this.releasedAt = Instant.now();
    // }

    public void consume() {

    if (status != LedgerReservationStatus.ACTIVE) {
        throw new IllegalStateException(
                "Only active reservations can be consumed"
        );
    }
    ensureActive();
    this.status = LedgerReservationStatus.CONSUMED;
    this.consumedAt = Instant.now();
}

public void release() {

    if (status != LedgerReservationStatus.ACTIVE) {
        throw new IllegalStateException(
                "Only active reservations can be released"
        );
    }
    ensureActive();
    this.status = LedgerReservationStatus.RELEASED;
    this.releasedAt = Instant.now();
}

    public void expire(Instant now) {
        ensureActive();

        if (!this.expiresAt.isBefore(now)) {
            throw new IllegalStateException(
                    "Reservation has not expired");
        }

        this.status = LedgerReservationStatus.EXPIRED;
        this.releasedAt = now;
    }

    private void ensureActive() {
        if (this.status != LedgerReservationStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Only active reservations can change state");
        }
    }

    public Long getId() {
        return id;
    }

    public String getReservationRef() {
        return reservationRef;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public LedgerAccountEntity getLedgerAccount() {
        return ledgerAccount;
    }

    public String getPaymentRef() {
        return paymentRef;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public LedgerReservationStatus getStatus() {
        return status;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getConsumedAt() {
        return consumedAt;
    }

    public Instant getReleasedAt() {
        return releasedAt;
    }
}
