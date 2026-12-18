package com.stranger.payment.ledger.application;

// import com.stranger.payment.ledger.application.command.LedgerPostingCommand;
// import com.stranger.payment.ledger.application.command.LedgerPostingLine;
// import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerEntryType;

// import org.springframework.stereotype.Component;

// import java.math.BigDecimal;
// import java.util.HashSet;
// import java.util.List;
// import java.util.Set;

// @Component
// public class LedgerPostingValidator {

//     public void validate(LedgerPostingCommand command) {

//         validateHeader(command);

//         List<LedgerPostingLine> entries = command.entries();

//         validateEntries(entries);
//         validateNoDuplicateAccounts(entries);
//         validateBalancedEntries(entries);
//         validateCommandAmount(command, entries);
//         validateCurrencies(command);
//     }

//     private void validateHeader(LedgerPostingCommand command) {

//         if (command == null) {
//             throw new IllegalArgumentException(
//                     "Ledger posting command is required"
//             );
//         }

//         if (command.amount() == null
//                 || command.amount().compareTo(BigDecimal.ZERO) <= 0) {
//             throw new IllegalArgumentException(
//                     "Posting amount must be positive"
//             );
//         }

//         if (command.currency() == null
//                 || !command.currency().matches("^[A-Z]{3}$")) {
//             throw new IllegalArgumentException(
//                     "Invalid currency code"
//             );
//         }

//         if (command.entries() == null || command.entries().size() < 2) {
//             throw new IllegalArgumentException(
//                     "At least two ledger entries are required"
//             );
//         }
//     }

//     private void validateEntries(List<LedgerPostingLine> entries) {

//         for (LedgerPostingLine entry : entries) {

//             if (entry == null) {
//                 throw new IllegalArgumentException(
//                         "Ledger entry cannot be null"
//                 );
//             }

//             if (entry.ledgerAccountRef() == null
//                     || entry.ledgerAccountRef().isBlank()) {
//                 throw new IllegalArgumentException(
//                         "Ledger account reference is required"
//                 );
//             }

//             if (entry.entryType() == null) {
//                 throw new IllegalArgumentException(
//                         "Ledger entry type is required"
//                 );
//             }

//             if (entry.amount() == null
//                     || entry.amount().compareTo(BigDecimal.ZERO) <= 0) {
//                 throw new IllegalArgumentException(
//                         "Ledger entry amount must be positive"
//                 );
//             }

//             if (entry.amount().scale() > 4) {
//                 throw new IllegalArgumentException(
//                         "Ledger entry supports maximum 4 decimal places"
//                 );
//             }

//             if (entry.amount().precision() > 19) {
//                 throw new IllegalArgumentException(
//                         "Ledger entry exceeds maximum precision"
//                 );
//             }
//         }
//     }

//     private void validateNoDuplicateAccounts(
//             List<LedgerPostingLine> entries
//     ) {
//         Set<String> accountRefs = new HashSet<>();

//         for (LedgerPostingLine entry : entries) {
//             if (!accountRefs.add(entry.ledgerAccountRef())) {
//                 throw new IllegalArgumentException(
//                         "Duplicate ledger account in posting: "
//                                 + entry.ledgerAccountRef()
//                 );
//             }
//         }
//     }

//     private void validateBalancedEntries(
//             List<LedgerPostingLine> entries
//     ) {
//         BigDecimal debit = entries.stream()
//                 .filter(e -> e.entryType() == LedgerEntryType.DEBIT)
//                 .map(LedgerPostingLine::amount)
//                 .reduce(BigDecimal.ZERO, BigDecimal::add);

//         BigDecimal credit = entries.stream()
//                 .filter(e -> e.entryType() == LedgerEntryType.CREDIT)
//                 .map(LedgerPostingLine::amount)
//                 .reduce(BigDecimal.ZERO, BigDecimal::add);

//         if (debit.compareTo(credit) != 0) {
//             throw new IllegalArgumentException(
//                     "Ledger debit and credit totals must match"
//             );
//         }
//     }

//     private void validateCommandAmount(
//             LedgerPostingCommand command,
//             List<LedgerPostingLine> entries
//     ) {
//         BigDecimal totalDebit = entries.stream()
//                 .filter(e -> e.entryType() == LedgerEntryType.DEBIT)
//                 .map(LedgerPostingLine::amount)
//                 .reduce(BigDecimal.ZERO, BigDecimal::add);

//         if (totalDebit.compareTo(command.amount()) != 0) {
//             throw new IllegalArgumentException(
//                     "Ledger transaction amount does not match debit total"
//             );
//         }
//     }

//     private void validateCurrencies(LedgerPostingCommand command) {

//         // LedgerPostingLine currently has no currency field.
//         // Every line inherits the transaction currency.
//         // Account currency must be validated after accounts are loaded.
//     }
// }

import com.stranger.payment.ledger.application.command.LedgerPostingCommand;
import com.stranger.payment.ledger.application.command.LedgerPostingLine;
import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerEntryType;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

@Component
public class LedgerPostingValidator {

    public void validate(LedgerPostingCommand command) {

        if (command == null) {
            throw new IllegalArgumentException("Posting command is required.");
        }

        if (command.amount() == null
                || command.amount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Invalid transaction amount.");
        }

        if (command.entries() == null || command.entries().size() < 2) {
            throw new IllegalArgumentException(
                    "At least two ledger entries are required."
            );
        }

        Set<String> accountRefs = new HashSet<>();

        BigDecimal debit = BigDecimal.ZERO;
        BigDecimal credit = BigDecimal.ZERO;

        for (LedgerPostingLine line : command.entries()) {

            if (line == null
                    || line.ledgerAccountRef() == null
                    || line.amount() == null
                    || line.entryType() == null) {
                throw new IllegalArgumentException(
                        "Invalid ledger posting line."
                );
            }

            if (line.amount().compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException(
                        "Ledger entry amount must be positive."
                );
            }

            if (!accountRefs.add(line.ledgerAccountRef())) {
                throw new IllegalArgumentException(
                        "Duplicate ledger account in posting."
                );
            }

            if (line.entryType() == LedgerEntryType.DEBIT) {
                debit = debit.add(line.amount());
            } else {
                credit = credit.add(line.amount());
            }
        }

        if (debit.compareTo(credit) != 0) {
            throw new IllegalArgumentException(
                    "Ledger debit and credit totals must balance."
            );
        }

        if (debit.compareTo(command.amount()) != 0) {
            throw new IllegalArgumentException(
                    "Ledger entries do not match transaction amount."
            );
        }
    }
}