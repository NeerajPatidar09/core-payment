package com.stranger.payment.reconciliation.application;

import com.stranger.payment.account.infrastructure.presistence.AccountBalanceProjectionEntity;
import com.stranger.payment.account.infrastructure.presistence.repository.AccountBalanceProjectionRepository;
import com.stranger.payment.ledger.application.BalanceProjectionIntegrityValidator;
import com.stranger.payment.ledger.infrastructure.persistence.LedgerAccountEntity;
import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerEntryType;
import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerTransactionStatus;
import com.stranger.payment.ledger.infrastructure.persistence.enums.NormalBalance;
import com.stranger.payment.ledger.infrastructure.persistence.repository.*;
import com.stranger.payment.reconciliation.api.response.AccountReconciliationResult;
import com.stranger.payment.reconciliation.infrastructure.enums.ReconciliationStatus;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class LedgerReconciliationService {

        private final LedgerAccountRepository accountRepository;
        private final LedgerEntryRepository entryRepository;
        private final AccountBalanceProjectionRepository projectionRepository;
        private final BalanceProjectionIntegrityValidator balanceProjectionIntegrityValidator;

        public LedgerReconciliationService(
                        LedgerAccountRepository accountRepository,
                        LedgerEntryRepository entryRepository,
                        AccountBalanceProjectionRepository projectionRepository,BalanceProjectionIntegrityValidator balanceProjectionIntegrityValidator) {
                this.accountRepository = accountRepository;
                this.entryRepository = entryRepository;
                this.projectionRepository = projectionRepository;
                this.balanceProjectionIntegrityValidator = balanceProjectionIntegrityValidator;
        }

        @Transactional(readOnly = true)
        public AccountReconciliationResult reconcileAccount(
                        String ledgerAccountRef) {

                LedgerAccountEntity account = accountRepository
                                .findByLedgerAccountRef(ledgerAccountRef)
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "Ledger account not found: " + ledgerAccountRef));
                long currencyMismatches = entryRepository.countCurrencyMismatches(
                                account.getId(),
                                account.getCurrency(),
                                LedgerTransactionStatus.POSTED);

                if (currencyMismatches > 0) {
                        return new AccountReconciliationResult(
                                        account.getLedgerAccountRef(),
                                        account.getCurrency(),
                                        BigDecimal.ZERO,
                                        null,
                                        null,
                                        ReconciliationStatus.INVALID_LEDGER);
                }
                AccountLedgerTotals totals = entryRepository.calculatePostedTotals(
                                account.getId(),
                                LedgerEntryType.DEBIT,
                                LedgerEntryType.CREDIT,
                                LedgerTransactionStatus.POSTED);

                BigDecimal debits = zeroIfNull(totals.getTotalDebit());
                BigDecimal credits = zeroIfNull(totals.getTotalCredit());

                BigDecimal expectedBalance = account.getNormalBalance() == NormalBalance.CREDIT
                                ? credits.subtract(debits)
                                : debits.subtract(credits);

                AccountBalanceProjectionEntity projection = projectionRepository
                                .findByLedgerAccount_Id(account.getId())
                                .orElse(null);

                balanceProjectionIntegrityValidator.validate(projection);

                if (projection == null) {
                        return new AccountReconciliationResult(
                                        account.getLedgerAccountRef(),
                                        account.getCurrency(),
                                        expectedBalance,
                                        null,
                                        null,
                                        ReconciliationStatus.MISSING_PROJECTION);
                }

                BigDecimal actualBalance = zeroIfNull(projection.getPostedBalance());

                BigDecimal difference = expectedBalance.subtract(actualBalance);

                ReconciliationStatus status = difference.compareTo(BigDecimal.ZERO) == 0
                                ? ReconciliationStatus.MATCHED
                                : ReconciliationStatus.MISMATCHED;

                return new AccountReconciliationResult(
                                account.getLedgerAccountRef(),
                                account.getCurrency(),
                                expectedBalance,
                                actualBalance,
                                difference,
                                status);
        }

        private BigDecimal zeroIfNull(BigDecimal value) {
                return value == null ? BigDecimal.ZERO : value;
        }

        @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
        public List<AccountReconciliationResult> reconcileAllAccounts() {

                return accountRepository.findAll()
                                .stream()
                                .map(account -> reconcileAccount(
                                                account.getLedgerAccountRef()))
                                .toList();
        }
}