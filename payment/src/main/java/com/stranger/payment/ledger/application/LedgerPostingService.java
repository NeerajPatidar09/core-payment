package com.stranger.payment.ledger.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.stranger.payment.account.infrastructure.presistence.AccountBalanceProjectionEntity;
import com.stranger.payment.account.infrastructure.presistence.repository.AccountBalanceProjectionRepository;
import com.stranger.payment.ledger.api.request.LedgerPostingResult;
import com.stranger.payment.ledger.application.command.LedgerPostingCommand;
import com.stranger.payment.ledger.application.command.LedgerPostingLine;
import com.stranger.payment.ledger.infrastructure.persistence.LedgerAccountEntity;
import com.stranger.payment.ledger.infrastructure.persistence.LedgerEntryEntity;
import com.stranger.payment.ledger.infrastructure.persistence.LedgerReservationEntity;
import com.stranger.payment.ledger.infrastructure.persistence.LedgerTransactionEntity;
import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerAccountStatus;
import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerAccountType;
import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerEntryType;
import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerReservationStatus;
import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerTransactionStatus;
import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerTransactionType;
import com.stranger.payment.ledger.infrastructure.persistence.repository.LedgerAccountRepository;
import com.stranger.payment.ledger.infrastructure.persistence.repository.LedgerEntryRepository;
import com.stranger.payment.ledger.infrastructure.persistence.repository.LedgerReservationRepository;
import com.stranger.payment.ledger.infrastructure.persistence.repository.LedgerTransactionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class LedgerPostingService {

        private final LedgerAccountRepository ledgerAccountRepository;
        private final LedgerTransactionRepository ledgerTransactionRepository;
        private final LedgerEntryRepository ledgerEntryRepository;
        private final AccountBalanceProjectionRepository balanceProjectionRepository;
        private final LedgerReservationRepository reservationRepository;
        private final LedgerOutboxService ledgerOutboxService;
        private final LedgerIntegrityValidator integrityValidator;
        private final LedgerPostingValidator postingValidator;

        // public LedgerPostingService(LedgerPostingValidator postingValidator) {
        // this.postingValidator = postingValidator;
        // }

        @Transactional
        public LedgerPostingResult post(LedgerPostingCommand command) {
                integrityValidator.validate(command);
                validateCommand(command);
                postingValidator.validate(command);
                // 1. Idempotency check
                var existing = ledgerTransactionRepository
                                .findByPostingIdempotencyKey(command.postingIdempotencyKey());

                if (existing.isPresent()) {
                        LedgerTransactionEntity transaction = existing.get();

                        validateIdempotentReplay(transaction, command);

                        return toResult(transaction, true);
                }

                // 2. Lock accounts in deterministic order
                List<String> accountRefs = command.entries()
                                .stream()
                                .map(LedgerPostingLine::ledgerAccountRef)
                                .distinct()
                                .sorted()
                                .toList();

                Map<String, LedgerAccountEntity> accounts = new HashMap<>();

                for (String accountRef : accountRefs) {

                        LedgerAccountEntity account = ledgerAccountRepository
                                        .findByRefForUpdate(accountRef)
                                        .orElseThrow(() -> new IllegalArgumentException(
                                                        "Ledger account not found: " + accountRef));

                        if (account.getStatus() != LedgerAccountStatus.ACTIVE) {
                                throw new IllegalStateException(
                                                "Ledger account is not active: " + accountRef);
                        }

                        if (!account.getCurrency().equals(command.currency())) {
                                throw new IllegalArgumentException(
                                                "Ledger account currency mismatch: " + accountRef);
                        }

                        accounts.put(accountRef, account);
                }

                // 3. Lock balance projections in deterministic order
                List<LedgerAccountEntity> orderedAccounts = accounts.values()
                                .stream()
                                .sorted(Comparator.comparing(LedgerAccountEntity::getId))
                                .toList();

                Map<String, AccountBalanceProjectionEntity> projections = new HashMap<>();

                for (LedgerAccountEntity account : orderedAccounts) {

                        AccountBalanceProjectionEntity projection = balanceProjectionRepository
                                        .findByAccountIdForUpdate(account.getId())
                                        .orElseThrow(() -> new IllegalStateException(
                                                        "Balance projection missing for account: "
                                                                        + account.getLedgerAccountRef()));

                        projections.put(account.getLedgerAccountRef(), projection);
                }

                // 4. Validate transaction-specific account relationships
                validateAccountRelationships(command, accounts);
                LedgerReservationEntity reservation = null;

                if (command.transactionType() == LedgerTransactionType.WALLET_WITHDRAWAL) {

                        reservation = validateWithdrawalReservation(
                                        command,
                                        accounts,
                                        projections);

                } else if (command.reservationRef() != null) {

                        throw new IllegalArgumentException(
                                        "Reservations are only supported for wallet withdrawals");
                }
                if (reservation != null) {

                        LedgerAccountEntity reservedAccount = reservation.getLedgerAccount();

                        AccountBalanceProjectionEntity projection = projections
                                        .get(reservedAccount.getLedgerAccountRef());

                        projection.consumeReservation(reservation.getAmount());

                        reservation.consume();
                }

                // 5. Create transaction header
                LedgerTransactionEntity transaction = LedgerTransactionEntity.create(
                                command.ledgerTransactionRef(),
                                command.postingIdempotencyKey(),
                                command.paymentRef(),
                                command.transactionType(),
                                command.amount(),
                                command.currency(),
                                command.description(),
                                null);

                transaction = ledgerTransactionRepository.save(transaction);

                // 6. Create entries and update projections
                List<LedgerEntryEntity> entries = new ArrayList<>();

                for (LedgerPostingLine line : command.entries()) {

                        LedgerAccountEntity account = accounts.get(
                                        line.ledgerAccountRef());

                        AccountBalanceProjectionEntity projection = projections.get(
                                        line.ledgerAccountRef());

                        String entryRef = "LE-" + UUID.randomUUID();

                        LedgerEntryEntity entry = LedgerEntryEntity.create(
                                        entryRef,
                                        transaction,
                                        account,
                                        line.entryType(),
                                        line.amount());

                        entries.add(entry);

                        projection.applyPostedEntry(entry);
                }

                // 7. Persist entries
                ledgerEntryRepository.saveAll(entries);

                // 8. Verify wallet available balances after posting
                for (LedgerAccountEntity account : orderedAccounts) {

                        if (account.isCustomerWallet()) {

                                AccountBalanceProjectionEntity projection = projections
                                                .get(account.getLedgerAccountRef());

                                if (projection.getAvailableBalance()
                                                .compareTo(BigDecimal.ZERO) < 0) {

                                        throw new IllegalStateException(
                                                        "Insufficient available wallet balance: "
                                                                        + account.getLedgerAccountRef());
                                }
                        }
                }

                // 9. Mark transaction posted
                transaction.markPosted();
                ledgerTransactionRepository.save(transaction);
                ledgerOutboxService.createLedgerPostedEvent(transaction);

                return toResult(transaction, false);
        }

        private void validateCommand(LedgerPostingCommand command) {

                if (command.entries() == null || command.entries().size() < 2) {
                        throw new IllegalArgumentException(
                                        "At least two ledger entries are required");
                }

                BigDecimal debit = command.entries().stream()
                                .filter(e -> e.entryType() == LedgerEntryType.DEBIT)
                                .map(LedgerPostingLine::amount)
                                .reduce(BigDecimal.ZERO, BigDecimal::add);

                BigDecimal credit = command.entries().stream()
                                .filter(e -> e.entryType() == LedgerEntryType.CREDIT)
                                .map(LedgerPostingLine::amount)
                                .reduce(BigDecimal.ZERO, BigDecimal::add);

                if (debit.compareTo(credit) != 0) {
                        throw new IllegalArgumentException(
                                        "Ledger debit and credit totals must be equal");
                }

                if (debit.compareTo(command.amount()) != 0) {
                        throw new IllegalArgumentException(
                                        "Ledger transaction amount does not match posting totals");
                }

                Set<String> accountRefs = new HashSet<>();

                for (LedgerPostingLine line : command.entries()) {
                        if (!accountRefs.add(line.ledgerAccountRef())) {
                                throw new IllegalArgumentException(
                                                "Duplicate ledger account in posting lines: "
                                                                + line.ledgerAccountRef());
                        }
                }
        }

        private void validateIdempotentReplay(
                        LedgerTransactionEntity existing,
                        LedgerPostingCommand command) {

                if (existing.getStatus() != LedgerTransactionStatus.POSTED) {
                        throw new IllegalStateException(
                                        "Existing idempotent transaction is not posted");
                }

                if (existing.getAmount().compareTo(command.amount()) != 0
                                || !existing.getCurrency().equals(command.currency())
                                || !existing.getPaymentRef().equals(command.paymentRef())
                                || existing.getTransactionType() != command.transactionType()) {

                        throw new IllegalStateException(
                                        "Idempotency key was already used with different transaction data");
                }

                var persistedEntries = ledgerEntryRepository
                                .findByLedgerTransaction_Id(existing.getId());

                if (persistedEntries.size() != command.entries().size()) {
                        throw new IllegalStateException(
                                        "Idempotency key was reused with different ledger entries");
                }

                var expected = command.entries().stream()
                                .sorted(java.util.Comparator.comparing(
                                                LedgerPostingLine::ledgerAccountRef))
                                .toList();

                var actual = persistedEntries.stream()
                                .sorted(java.util.Comparator.comparing(
                                                entry -> entry.getLedgerAccount().getLedgerAccountRef()))
                                .toList();

                for (int i = 0; i < expected.size(); i++) {

                        var expectedLine = expected.get(i);
                        var actualEntry = actual.get(i);

                        if (!expectedLine.ledgerAccountRef().equals(
                                        actualEntry.getLedgerAccount().getLedgerAccountRef())
                                        || expectedLine.entryType() != actualEntry.getEntryType()
                                        || expectedLine.amount().compareTo(
                                                        actualEntry.getAmount()) != 0) {

                                throw new IllegalStateException(
                                                "Idempotency key was reused with different ledger entries");
                        }
                }
        }

        private void validateAccountRelationships(
                        LedgerPostingCommand command,
                        Map<String, LedgerAccountEntity> accounts) {

                List<LedgerPostingLine> debits = command.entries()
                                .stream()
                                .filter(line -> line.entryType() == LedgerEntryType.DEBIT)
                                .toList();

                List<LedgerPostingLine> credits = command.entries()
                                .stream()
                                .filter(line -> line.entryType() == LedgerEntryType.CREDIT)
                                .toList();

                switch (command.transactionType()) {

                        case WALLET_TRANSFER -> {

                                if (debits.size() != 1 || credits.size() != 1) {
                                        throw new IllegalArgumentException(
                                                        "Wallet transfer requires exactly one debit and one credit");
                                }

                                LedgerAccountEntity debitAccount = accounts.get(debits.get(0).ledgerAccountRef());

                                LedgerAccountEntity creditAccount = accounts.get(credits.get(0).ledgerAccountRef());

                                requireAccountType(
                                                debitAccount,
                                                LedgerAccountType.CUSTOMER_WALLET);

                                requireAccountType(
                                                creditAccount,
                                                LedgerAccountType.CUSTOMER_WALLET);

                                if (debitAccount.getId().equals(creditAccount.getId())) {
                                        throw new IllegalArgumentException(
                                                        "Sender and receiver wallets must be different");
                                }

                                if (debits.get(0).amount().compareTo(credits.get(0).amount()) != 0) {
                                        throw new IllegalArgumentException(
                                                        "Wallet transfer debit and credit amounts must match");
                                }
                        }

                        case WALLET_FUNDING -> {

                                requireSingleDebitAndCredit(debits, credits);

                                requireAccountType(
                                                accounts.get(debits.get(0).ledgerAccountRef()),
                                                LedgerAccountType.PLATFORM_CLEARING);

                                requireAccountType(
                                                accounts.get(credits.get(0).ledgerAccountRef()),
                                                LedgerAccountType.CUSTOMER_WALLET);
                        }

                        case WALLET_WITHDRAWAL -> {

                                requireSingleDebitAndCredit(debits, credits);

                                requireAccountType(
                                                accounts.get(debits.get(0).ledgerAccountRef()),
                                                LedgerAccountType.CUSTOMER_WALLET);

                                requireAccountType(
                                                accounts.get(credits.get(0).ledgerAccountRef()),
                                                LedgerAccountType.PLATFORM_CLEARING);
                        }

                        case FEE_CHARGE -> {

                                requireSingleDebitAndCredit(debits, credits);

                                requireAccountType(
                                                accounts.get(debits.get(0).ledgerAccountRef()),
                                                LedgerAccountType.CUSTOMER_WALLET);

                                requireAccountType(
                                                accounts.get(credits.get(0).ledgerAccountRef()),
                                                LedgerAccountType.FEE_REVENUE);
                        }

                        case PAYMENT_REFUND, PAYMENT_REVERSAL -> {
                                throw new UnsupportedOperationException(
                                                "Refund and reversal posting require dedicated original-transaction validation");
                        }
                }
        }

        private void requireSingleDebitAndCredit(
                        List<LedgerPostingLine> debits,
                        List<LedgerPostingLine> credits) {

                if (debits.size() != 1 || credits.size() != 1) {
                        throw new IllegalArgumentException(
                                        "This transaction type requires exactly one debit and one credit");
                }

                if (debits.get(0).amount().compareTo(credits.get(0).amount()) != 0) {
                        throw new IllegalArgumentException(
                                        "Debit and credit amounts must match");
                }
        }

        private void requireAccountType(
                        LedgerAccountEntity account,
                        LedgerAccountType expectedType) {

                if (account == null || account.getAccountType() != expectedType) {
                        throw new IllegalArgumentException(
                                        "Invalid ledger account type. Expected: " + expectedType);
                }
        }

        private LedgerPostingResult toResult(
                        LedgerTransactionEntity transaction,
                        boolean replayed) {

                return new LedgerPostingResult(
                                transaction.getLedgerTransactionRef(),
                                transaction.getPaymentRef(),
                                transaction.getStatus(),
                                transaction.getAmount(),
                                transaction.getCurrency(),
                                transaction.getPostedAt(),
                                replayed);
        }

        private LedgerReservationEntity validateWithdrawalReservation(
                        LedgerPostingCommand command,
                        Map<String, LedgerAccountEntity> accounts,
                        Map<String, AccountBalanceProjectionEntity> projections) {

                if (command.reservationRef() == null
                                || command.reservationRef().isBlank()) {

                        throw new IllegalArgumentException(
                                        "Withdrawal requires a reservation reference");
                }

                LedgerReservationEntity reservation = reservationRepository
                                .findByRefForUpdate(command.reservationRef())
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "Ledger reservation not found"));

                if (reservation.getStatus() != LedgerReservationStatus.ACTIVE) {
                        throw new IllegalStateException(
                                        "Reservation is not active");
                }

                if (!reservation.getExpiresAt().isAfter(Instant.now())) {
                        throw new IllegalStateException(
                                        "Reservation has expired; reconcile its payment outcome before releasing funds");
                }

                if (!reservation.getPaymentRef().equals(command.paymentRef())) {
                        throw new IllegalArgumentException(
                                        "Reservation payment reference mismatch");
                }

                if (reservation.getAmount().compareTo(command.amount()) != 0) {
                        throw new IllegalArgumentException(
                                        "Reservation amount does not match withdrawal amount");
                }

                if (!reservation.getCurrency().equals(command.currency())) {
                        throw new IllegalArgumentException(
                                        "Reservation currency mismatch");
                }

                LedgerPostingLine debitLine = command.entries()
                                .stream()
                                .filter(line -> line.entryType() == LedgerEntryType.DEBIT)
                                .findFirst()
                                .orElseThrow();

                LedgerAccountEntity debitAccount = accounts.get(debitLine.ledgerAccountRef());

                if (!reservation.getLedgerAccount().getId().equals(debitAccount.getId())) {
                        throw new IllegalArgumentException(
                                        "Reservation does not belong to the withdrawal wallet");
                }

                AccountBalanceProjectionEntity projection = projections.get(debitAccount.getLedgerAccountRef());

                if (projection.getReservedBalance().compareTo(reservation.getAmount()) < 0) {
                        throw new IllegalStateException(
                                        "Projection does not contain sufficient reserved funds");
                }

                return reservation;
        }

        private void validateLoadedAccounts(LedgerPostingCommand command, Map<String, LedgerAccountEntity> accounts) {
                for (LedgerPostingLine line : command.entries()) {

                        LedgerAccountEntity account = accounts.get(line.ledgerAccountRef());

                        if (account == null) {
                                throw new IllegalArgumentException(
                                                "Ledger account not found: "
                                                                + line.ledgerAccountRef());
                        }

                        if (account.getStatus() != LedgerAccountStatus.ACTIVE) {
                                throw new IllegalStateException(
                                                "Ledger account is not active: "
                                                                + line.ledgerAccountRef());
                        }

                        if (!account.getCurrency().equals(command.currency())) {
                                throw new IllegalArgumentException(
                                                "Ledger account currency mismatch: "
                                                                + line.ledgerAccountRef());
                        }
                }
        }
}