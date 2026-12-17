package com.stranger.payment.account.infrastructure.presistence;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

import com.stranger.payment.ledger.infrastructure.persistence.LedgerAccountEntity;
import com.stranger.payment.ledger.infrastructure.persistence.LedgerEntryEntity;
import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerAccountType;
import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerEntryType;
import com.stranger.payment.ledger.infrastructure.persistence.enums.NormalBalance;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

@Entity
@Table(name = "account_balance_projections", uniqueConstraints = {
        @UniqueConstraint(name = "uk_balance_ledger_account", columnNames = "ledger_account_id")
}, indexes = {
        @Index(name = "idx_balance_currency", columnList = "currency")
})
public class AccountBalanceProjectionEntity {

    private static final BigDecimal ZERO = new BigDecimal("0.00");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ledger_account_id", nullable = false, foreignKey = @ForeignKey(name = "fk_balance_ledger_account"))
    private LedgerAccountEntity ledgerAccount;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "posted_balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal postedBalance;

    @Column(name = "reserved_balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal reservedBalance;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected AccountBalanceProjectionEntity() {
    }

    public static AccountBalanceProjectionEntity create(
            LedgerAccountEntity account) {

        Objects.requireNonNull(
                account,
                "Ledger account is required");

        AccountBalanceProjectionEntity projection = new AccountBalanceProjectionEntity();

        projection.ledgerAccount = account;
        projection.currency = account.getCurrency();
        projection.postedBalance = ZERO;
        projection.reservedBalance = ZERO;

        return projection;
    }

    @PrePersist
    protected void onCreate() {
        this.updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    private void validateBalanceIntegrity() {

    if (postedBalance == null || reservedBalance == null) {
        throw new IllegalStateException(
                "Wallet balance values cannot be null"
        );
    }

    if (reservedBalance.compareTo(BigDecimal.ZERO) < 0) {
        throw new IllegalStateException(
                "Reserved balance cannot be negative"
        );
    }

    if (ledgerAccount.getAccountType() == LedgerAccountType.CUSTOMER_WALLET
            && postedBalance.compareTo(BigDecimal.ZERO) < 0) {
        throw new IllegalStateException(
                "Customer wallet posted balance cannot be negative"
        );
    }

    if (reservedBalance.compareTo(postedBalance) > 0) {
        throw new IllegalStateException(
                "Reserved balance cannot exceed posted balance"
        );
    }
}

    /**
     * Apply a posted ledger entry to this projection.
     *
     * Positive normalized balance:
     * - CREDIT increases a CREDIT-normal account.
     * - DEBIT increases a DEBIT-normal account.
     */
    public void applyPostedEntry(LedgerEntryEntity entry) {

        Objects.requireNonNull(entry, "Ledger entry is required");

        if (!Objects.equals(
                entry.getLedgerAccount().getId(),
                this.ledgerAccount.getId())) {
            throw new IllegalArgumentException(
                    "Ledger entry belongs to a different account");
        }

        if (!this.currency.equals(entry.getCurrency())) {
            throw new IllegalArgumentException(
                    "Entry currency does not match projection currency");
        }

        NormalBalance normalBalance = this.ledgerAccount.getNormalBalance();

        boolean increasesBalance = (normalBalance == NormalBalance.CREDIT
                && entry.getEntryType() == LedgerEntryType.CREDIT)
                ||
                (normalBalance == NormalBalance.DEBIT
                        && entry.getEntryType() == LedgerEntryType.DEBIT);

        BigDecimal newBalance = increasesBalance
                ? this.postedBalance.add(entry.getAmount())
                : this.postedBalance.subtract(entry.getAmount());

        if (newBalance.signum() < 0
                && this.ledgerAccount.getAccountType() == LedgerAccountType.CUSTOMER_WALLET) {
            throw new IllegalStateException(
                    "Insufficient wallet balance");
        }

        this.postedBalance = newBalance;
    }

    /**
     * Reserve wallet funds for a pending operation.
     */
    public void reserve(BigDecimal amount) {

        validatePositiveAmount(amount);

        if (this.ledgerAccount.getAccountType() != LedgerAccountType.CUSTOMER_WALLET) {
            throw new IllegalStateException(
                    "Reservations are only supported for customer wallets");
        }

        if (getAvailableBalance().compareTo(amount) < 0) {
            throw new IllegalStateException(
                    "Insufficient available wallet balance");
        }

        this.reservedBalance = this.reservedBalance.add(amount);
    }

    /**
     * Release previously reserved funds.
     */
    public void release(BigDecimal amount) {

        validatePositiveAmount(amount);

        if (this.reservedBalance.compareTo(amount) < 0) {
            throw new IllegalStateException(
                    "Release amount exceeds reserved balance");
        }

        this.reservedBalance = this.reservedBalance.subtract(amount);
    }

    public BigDecimal getAvailableBalance() {
        validateBalanceIntegrity();
    return this.postedBalance.subtract(this.reservedBalance);
}

    private void validatePositiveAmount(BigDecimal amount) {

        if (amount == null
                || amount.signum() <= 0
                || amount.scale() > 2) {
            throw new IllegalArgumentException(
                    "Amount must be positive with at most 2 decimal places");
        }
    }

    public void consumeReservation(BigDecimal amount) {

        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Reservation consumption amount must be positive");
        }

        if (reservedBalance.compareTo(amount) < 0) {
            throw new IllegalStateException(
                    "Insufficient reserved balance");
        }

        reservedBalance = reservedBalance.subtract(amount);
        updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public LedgerAccountEntity getLedgerAccount() {
        return ledgerAccount;
    }

    public String getCurrency() {
        return currency;
    }

    public BigDecimal getPostedBalance() {
        return postedBalance;
    }

    public BigDecimal getReservedBalance() {
        return reservedBalance;
    }

    public Long getVersion() {
        return version;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
