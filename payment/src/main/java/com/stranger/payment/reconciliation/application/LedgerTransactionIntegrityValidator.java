// package com.stranger.payment.reconciliation.application;

// import com.stranger.payment.ledger.infrastructure.persistence.LedgerTransactionEntity;
// import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerEntryType;
// import com.stranger.payment.ledger.infrastructure.persistence.repository
//         .LedgerEntryRepository;

// import org.springframework.stereotype.Component;
// import org.springframework.transaction.annotation.Transactional;

// import java.math.BigDecimal;

// @Component
// public class LedgerTransactionIntegrityValidator {

//     private final LedgerEntryRepository entryRepository;

//     public LedgerTransactionIntegrityValidator(
//             LedgerEntryRepository entryRepository
//     ) {
//         this.entryRepository = entryRepository;
//     }

//     @Transactional(readOnly = true)
//     public boolean isBalanced(LedgerTransactionEntity transaction) {

//         BigDecimal debit = entryRepository
//                 .sumAmountByTransactionAndEntryType(
//                         transaction.getId(),
//                         LedgerEntryType.DEBIT
//                 );

//         BigDecimal credit = entryRepository
//                 .sumAmountByTransactionAndEntryType(
//                         transaction.getId(),
//                         LedgerEntryType.CREDIT
//                 );

//         if (debit == null) {
//             debit = BigDecimal.ZERO;
//         }

//         if (credit == null) {
//             credit = BigDecimal.ZERO;
//         }

//         return debit.compareTo(credit) == 0
//                 && debit.compareTo(transaction.getAmount()) == 0;
//     }
// }