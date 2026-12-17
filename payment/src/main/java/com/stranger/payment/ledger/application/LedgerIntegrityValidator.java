package com.stranger.payment.ledger.application;

import com.stranger.payment.ledger.application.command.LedgerPostingCommand;
import com.stranger.payment.ledger.application.command.LedgerPostingLine;
import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerEntryType;

import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

@Component
public class LedgerIntegrityValidator {

    public void validate(LedgerPostingCommand command) {

        if (command == null) {
            throw new IllegalArgumentException("Posting command is required");
        }
        if (command.entries() == null || command.entries().size() < 2) {
            throw new IllegalArgumentException("At least two ledger entries are required");
        }
        BigDecimal totalDebit = BigDecimal.ZERO;
        BigDecimal totalCredit = BigDecimal.ZERO;
        Set<String> accountRefs = new HashSet<>();

        for (LedgerPostingLine line : command.entries()) {
            if (line.ledgerAccountRef() == null || line.ledgerAccountRef().isBlank()) {
                throw new IllegalArgumentException("Ledger account reference is required");
            }
            if (!accountRefs.add(line.ledgerAccountRef())) {
                throw new IllegalArgumentException("Duplicate ledger account in posting: "+ line.ledgerAccountRef());
            }
            if (line.amount() == null
                    || line.amount().compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException(
                        "Ledger entry amount must be positive"
                );
            }
            if (line.entryType() == LedgerEntryType.DEBIT) {
                totalDebit = totalDebit.add(line.amount());
            } else if (line.entryType() == LedgerEntryType.CREDIT) {
                totalCredit = totalCredit.add(line.amount());
            } else {
                throw new IllegalArgumentException("Unsupported ledger entry type");
            }
        }
        if (totalDebit.compareTo(totalCredit) != 0) {
            throw new IllegalStateException("Ledger posting is unbalanced");
        }
        if (totalDebit.compareTo(command.amount()) != 0) {
            throw new IllegalStateException("Ledger entries do not equal transaction amount");
        }
    }
    public void validateAccounts(
        LedgerPostingCommand command,
        java.util.Map<String, com.stranger.payment.ledger.infrastructure.persistence.LedgerAccountEntity> accounts
) {
    for (var line : command.entries()) {

        var account = accounts.get(line.ledgerAccountRef());

        if (account == null) {
            throw new IllegalArgumentException(
                    "Ledger account not found: " + line.ledgerAccountRef()
            );
        }

        if (account.getStatus()
                != com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerAccountStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Ledger account is not active: " + line.ledgerAccountRef()
            );
        }

        if (!account.getCurrency().equals(command.currency())) {
            throw new IllegalStateException(
                    "Ledger account currency does not match transaction currency"
            );
        }
    }
}
}