package com.stranger.payment.ledger.infrastructure.persistence;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerEntryType;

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
import jakarta.persistence.PreRemove;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "ledger_entries", uniqueConstraints = {
        @UniqueConstraint(name = "uk_ledger_entry_ref", columnNames = "entry_ref")
}, indexes = {
        @Index(name = "idx_entry_transaction", columnList = "ledger_transaction_id"),
        @Index(name = "idx_entry_account_created", columnList = "ledger_account_id, created_at"),
        @Index(name = "idx_entry_account_transaction", columnList = "ledger_account_id, ledger_transaction_id")
})
public class LedgerEntryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "entry_ref", nullable = false, length = 64, updatable = false)
    private String entryRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ledger_transaction_id", nullable = false, foreignKey = @ForeignKey(name = "fk_entry_ledger_transaction"))
    private LedgerTransactionEntity ledgerTransaction;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ledger_account_id", nullable = false, foreignKey = @ForeignKey(name = "fk_entry_ledger_account"))
    private LedgerAccountEntity ledgerAccount;

    @Enumerated(EnumType.STRING)
    @Column(name = "entry_type", nullable = false, length = 10)
    private LedgerEntryType entryType;

    @Column(name = "amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected LedgerEntryEntity() {
    }

    @PreUpdate
    public void preventUpdate() {
        throw new IllegalStateException(
                "Posted ledger entries cannot be modified");
    }

    @PreRemove
    public void preventDelete() {
        throw new IllegalStateException(
                "Ledger entries cannot be deleted");
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }

    public static LedgerEntryEntity create(
            String entryRef,
            LedgerTransactionEntity transaction,
            LedgerAccountEntity account,
            LedgerEntryType entryType,
            BigDecimal amount) {

        if (entryRef == null || entryRef.isBlank()) {
            throw new IllegalArgumentException(
                    "Entry reference is required");
        }

        Objects.requireNonNull(
                transaction,
                "Ledger transaction is required");

        Objects.requireNonNull(
                account,
                "Ledger account is required");

        Objects.requireNonNull(
                entryType,
                "Entry type is required");

        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Entry amount must be positive");
        }

        if (amount.scale() > 2) {
            throw new IllegalArgumentException(
                    "Entry amount cannot have more than 2 decimal places");
        }

        if (!transaction.getCurrency().equals(account.getCurrency())) {
            throw new IllegalArgumentException(
                    "Transaction and ledger account currencies do not match");
        }

        if (!transaction.getCurrency().matches("^[A-Z]{3}$")) {
            throw new IllegalArgumentException(
                    "Invalid currency");
        }

        LedgerEntryEntity entry = new LedgerEntryEntity();

        entry.entryRef = entryRef;
        entry.ledgerTransaction = transaction;
        entry.ledgerAccount = account;
        entry.entryType = entryType;
        entry.amount = amount;
        entry.currency = transaction.getCurrency();

        return entry;
    }

    public Long getId() {
        return id;
    }

    public String getEntryRef() {
        return entryRef;
    }

    public LedgerTransactionEntity getLedgerTransaction() {
        return ledgerTransaction;
    }

    public LedgerAccountEntity getLedgerAccount() {
        return ledgerAccount;
    }

    public LedgerEntryType getEntryType() {
        return entryType;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
