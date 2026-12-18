package com.stranger.payment.ledger.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.stranger.payment.account.infrastructure.presistence.AccountBalanceProjectionEntity;
import com.stranger.payment.account.infrastructure.presistence.repository.AccountBalanceProjectionRepository;
import com.stranger.payment.ledger.application.command.ReserveFundsCommand;
import com.stranger.payment.ledger.infrastructure.persistence.LedgerAccountEntity;
import com.stranger.payment.ledger.infrastructure.persistence.LedgerReservationEntity;
import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerAccountStatus;
import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerReservationStatus;
import com.stranger.payment.ledger.infrastructure.persistence.repository.LedgerAccountRepository;
import com.stranger.payment.ledger.infrastructure.persistence.repository.LedgerReservationRepository;
import com.stranger.payment.payment.infrastructure.persistence.PaymentEntity;

@Service
public class LedgerReservationService {

    private final LedgerAccountRepository ledgerAccountRepository;
    private final AccountBalanceProjectionRepository balanceRepository;
    private final LedgerReservationRepository reservationRepository;
    private final ReservationIdempotencyService idempotencyService;

    public LedgerReservationService(
            LedgerAccountRepository ledgerAccountRepository,
            AccountBalanceProjectionRepository balanceRepository,
            LedgerReservationRepository reservationRepository,ReservationIdempotencyService idempotencyService) {

        this.ledgerAccountRepository = ledgerAccountRepository;
        this.balanceRepository = balanceRepository;
        this.reservationRepository = reservationRepository;
        this.idempotencyService=idempotencyService;
    }

    /**
     * Reserve funds for a pending payment.
     */
    @Transactional
    public String reserveFunds(
            String reservationRef,
            String idempotencyKey,
            String ledgerAccountRef,
            String paymentRef,
            BigDecimal amount,
            String currency,
            Instant expiresAt) {

        validateRequest(
                reservationRef,
                idempotencyKey,
                ledgerAccountRef,
                paymentRef,
                amount,
                currency,
                expiresAt);

        // Lock account first.
        LedgerAccountEntity account = ledgerAccountRepository.findByRefForUpdate(ledgerAccountRef)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Ledger account not found"));

        if (account.getStatus() != LedgerAccountStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Ledger account is not active");
        }

        // Lock projection second.
        AccountBalanceProjectionEntity projection = balanceRepository.findByAccountIdForUpdate(account.getId())
                .orElseThrow(() -> new IllegalStateException(
                        "Account balance projection not found"));

        // Recheck idempotency after acquiring the account lock.
        var existing = reservationRepository.findByIdempotencyKey(idempotencyKey);

        if (existing.isPresent()) {
            LedgerReservationEntity reservation = existing.get();

            validateSameRequest(
                    reservation,
                    account,
                    paymentRef,
                    amount,
                    currency);

            return reservation.getReservationRef();
        }

        if (!account.getCurrency().equals(currency)) {
            throw new IllegalArgumentException(
                    "Reservation currency does not match account currency");
        }

        if (projection.getAvailableBalance().compareTo(amount) < 0) {
            throw new IllegalStateException(
                    "Insufficient available wallet balance");
        }

        // Increase reserved balance.
        projection.reserve(amount);

        // Create reservation record.
        LedgerReservationEntity reservation = LedgerReservationEntity.create(
                reservationRef,
                idempotencyKey,
                account,
                paymentRef,
                amount,
                currency,
                expiresAt);

        reservationRepository.save(reservation);

        return reservation.getReservationRef();
    }


@Transactional
public LedgerReservationEntity reserveFunds(ReserveFundsCommand command) {

    // 1. Validate expiry
    if (!command.expiresAt().isAfter(Instant.now())) {
        throw new IllegalArgumentException(
                "Reservation expiry must be in the future."
        );
    }

    // 2. Lock the ledger account
    LedgerAccountEntity account = ledgerAccountRepository
            .findByRefForUpdate(command.accountRef())
            .orElseThrow(() ->
                    new IllegalArgumentException("Ledger account not found."));

    // 3. Lock the balance projection
    AccountBalanceProjectionEntity projection =
            balanceRepository
                    .findByAccountIdForUpdate(account.getId())
                    .orElseThrow(() ->
                            new IllegalStateException(
                                    "Wallet balance projection not found."));

    // 4. Check idempotency
    var existing = reservationRepository
            .findByIdempotencyKey(command.idempotencyKey());

    if (existing.isPresent()) {
        return idempotencyService.validateAndReturnExisting(
                existing.get(), command);
    }

    // 5. Validate wallet
    if (account.getStatus() != LedgerAccountStatus.ACTIVE) {
        throw new IllegalStateException("Wallet account is not active.");
    }

    if (!account.getCurrency().equals(command.currency())) {
        throw new IllegalArgumentException("Currency mismatch.");
    }

    // 6. Check available balance
    if (projection.getAvailableBalance()
            .compareTo(command.amount()) < 0) {
        throw new IllegalStateException("Insufficient available balance.");
    }

    // 7. Reserve funds
    projection.reserve(command.amount());

    LedgerReservationEntity reservation =
            LedgerReservationEntity.create(
                    UUID.randomUUID().toString(),
                    command.idempotencyKey(),
                    account,
                    command.paymentRef(),
                    command.amount(),
                    command.currency(),
                    command.expiresAt()
            );

    reservationRepository.save(reservation);
    balanceRepository.save(projection);

    return reservation;
}


    /**
     * Release funds only after the payment outcome has been
     * authoritatively confirmed as cancelled or failed.
     *
     * Do not call this merely because an external request timed out.
     */
    @Transactional
    public void releaseAfterConfirmedNonSuccess(String reservationRef) {

        // Initial non-locking lookup to identify the account.
        LedgerReservationEntity initial = reservationRepository.findByReservationRef(reservationRef)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Reservation not found"));

        String accountRef = initial.getLedgerAccount().getLedgerAccountRef();

        // Follow the global lock order:
        // account -> projection -> reservation.

        LedgerAccountEntity account = ledgerAccountRepository.findByRefForUpdate(accountRef)
                .orElseThrow(() -> new IllegalStateException(
                        "Ledger account not found"));

        AccountBalanceProjectionEntity projection = balanceRepository.findByAccountIdForUpdate(account.getId())
                .orElseThrow(() -> new IllegalStateException(
                        "Balance projection not found"));

        LedgerReservationEntity reservation = reservationRepository.findByRefForUpdate(reservationRef)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Reservation not found"));

        if (reservation.getStatus() != LedgerReservationStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Only active reservations can be released");
        }

        if (!Objects.equals(
                reservation.getLedgerAccount().getId(),
                account.getId())) {
            throw new IllegalStateException(
                    "Reservation account mismatch");
        }

        // Both changes commit or roll back together.
        projection.release(reservation.getAmount());
        reservation.release();

        balanceRepository.save(projection);
        reservationRepository.save(reservation);
    }

    private void validateRequest(
            String reservationRef,
            String idempotencyKey,
            String ledgerAccountRef,
            String paymentRef,
            BigDecimal amount,
            String currency,
            Instant expiresAt) {

        if (reservationRef == null || reservationRef.isBlank()
                || idempotencyKey == null || idempotencyKey.isBlank()
                || ledgerAccountRef == null || ledgerAccountRef.isBlank()
                || paymentRef == null || paymentRef.isBlank()) {
            throw new IllegalArgumentException(
                    "Reservation references are required");
        }

        if (amount == null
                || amount.signum() <= 0
                || amount.scale() > 2) {
            throw new IllegalArgumentException(
                    "Amount must be positive with at most 2 decimal places");
        }

        if (currency == null
                || !currency.matches("^[A-Z]{3}$")) {
            throw new IllegalArgumentException(
                    "Invalid currency");
        }

        if (expiresAt == null
                || !expiresAt.isAfter(Instant.now())) {
            throw new IllegalArgumentException(
                    "Reservation expiry must be in the future");
        }
    }

    private void validateSameRequest(
            LedgerReservationEntity existing,
            LedgerAccountEntity account,
            String paymentRef,
            BigDecimal amount,
            String currency) {

        boolean sameRequest = existing.getLedgerAccount().getId().equals(account.getId())
                && existing.getPaymentRef().equals(paymentRef)
                && existing.getAmount().compareTo(amount) == 0
                && existing.getCurrency().equals(currency);

        if (!sameRequest) {
            throw new IllegalStateException(
                    "Idempotency key was already used with different request data");
        }

        if (existing.getStatus() != LedgerReservationStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Reservation already exists but is no longer active");
        }
    }

    public Object reserveForPayment(PaymentEntity payment) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'reserveForPayment'");
    }
}
