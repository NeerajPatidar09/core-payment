package com.stranger.payment.reconciliation.application;

import com.stranger.payment.ledger.infrastructure.persistence.LedgerTransactionEntity;
import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerEntryType;
import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerTransactionStatus;
import com.stranger.payment.ledger.infrastructure.persistence.repository.*;
import com.stranger.payment.reconciliation.api.response.TransactionReconciliationResult;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class LedgerTransactionReconciliationService {

        private final LedgerTransactionRepository transactionRepository;
        private final LedgerEntryRepository entryRepository;

        public LedgerTransactionReconciliationService(
                        LedgerTransactionRepository transactionRepository,
                        LedgerEntryRepository entryRepository) {
                this.transactionRepository = transactionRepository;
                this.entryRepository = entryRepository;
        }

        @Transactional(readOnly = true)
        public TransactionReconciliationResult reconcileTransaction(
                        String transactionRef) {

                LedgerTransactionEntity transaction = transactionRepository
                                .findByLedgerTransactionRef(transactionRef)
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "Ledger transaction not found: " + transactionRef));

                if (transaction.getStatus() != LedgerTransactionStatus.POSTED) {
                        throw new IllegalStateException(
                                        "Only POSTED transactions can be reconciled");
                }

                AccountLedgerTotals totals = entryRepository.calculateTransactionTotals(
                                transaction.getId(),
                                LedgerEntryType.DEBIT,
                                LedgerEntryType.CREDIT);

                BigDecimal debit = zeroIfNull(totals.getTotalDebit());
                BigDecimal credit = zeroIfNull(totals.getTotalCredit());

                boolean balanced = debit.compareTo(credit) == 0
                                && debit.compareTo(transaction.getAmount()) == 0;

                return new TransactionReconciliationResult(
                                transaction.getLedgerTransactionRef(),
                                debit,
                                credit,
                                balanced);
        }

        private BigDecimal zeroIfNull(BigDecimal value) {
                return value == null ? BigDecimal.ZERO : value;
        }
}