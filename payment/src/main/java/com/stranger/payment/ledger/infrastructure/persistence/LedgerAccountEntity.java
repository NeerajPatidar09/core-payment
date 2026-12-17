package com.stranger.payment.ledger.infrastructure.persistence;

import java.time.Instant;

import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerAccountStatus;
import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerAccountType;
import com.stranger.payment.ledger.infrastructure.persistence.enums.NormalBalance;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

@Entity
@Table(name = "ledger_accounts", uniqueConstraints = {
        @UniqueConstraint(name = "uk_ledger_account_ref", columnNames = "ledger_account_ref"),
        @UniqueConstraint(name = "uk_ledger_owner_type_currency", columnNames = {
                "owner_ref",
                "account_type",
                "currency"
        })
}, indexes = {
        @Index(name = "idx_ledger_account_owner", columnList = "owner_ref"),
        @Index(name = "idx_ledger_account_status", columnList = "status")
})
public class LedgerAccountEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(name = "ledger_account_ref", nullable = false, length = 64, updatable = false)
    private String ledgerAccountRef;

    @Enumerated(EnumType.STRING)
    @Column(name = "account_type", nullable = false, length = 40)
    private LedgerAccountType accountType;

    @NotBlank
    @Column(name = "owner_ref", nullable = false, length = 64)
    private String ownerRef;

    @Pattern(regexp = "^[A-Z]{3}$")
    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "normal_balance", nullable = false, length = 10)
    private NormalBalance normalBalance;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private LedgerAccountStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected LedgerAccountEntity() {
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;

        if (this.status == null) {
            this.status = LedgerAccountStatus.ACTIVE;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    // Domain factory method
    public static LedgerAccountEntity create(
            String ledgerAccountRef,
            LedgerAccountType accountType,
            String ownerRef,
            String currency,
            NormalBalance normalBalance) {

        LedgerAccountEntity account = new LedgerAccountEntity();

        account.ledgerAccountRef = ledgerAccountRef;
        account.accountType = accountType;
        account.ownerRef = ownerRef;
        account.currency = currency;
        account.normalBalance = normalBalance;
        account.status = LedgerAccountStatus.ACTIVE;

        return account;
    }

    public void freeze() {
        if (this.status == LedgerAccountStatus.CLOSED) {
            throw new IllegalStateException(
                    "Closed ledger account cannot be frozen");
        }

        this.status = LedgerAccountStatus.FROZEN;
    }

    public void activate() {
        if (this.status == LedgerAccountStatus.CLOSED) {
            throw new IllegalStateException(
                    "Closed ledger account cannot be activated");
        }

        this.status = LedgerAccountStatus.ACTIVE;
    }

    public void close() {
        if (this.status == LedgerAccountStatus.CLOSED) {
            throw new IllegalStateException(
                    "Ledger account is already closed");
        }

        this.status = LedgerAccountStatus.CLOSED;
    }

    public Long getId() {
        return id;
    }

    public String getLedgerAccountRef() {
        return ledgerAccountRef;
    }

    public LedgerAccountType getAccountType() {
        return accountType;
    }

    public String getOwnerRef() {
        return ownerRef;
    }

    public String getCurrency() {
        return currency;
    }

    public NormalBalance getNormalBalance() {
        return normalBalance;
    }

    public LedgerAccountStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public boolean isCustomerWallet() {
        return true;
    }
}
