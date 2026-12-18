package com.stranger.payment.ledger.application;

import org.springframework.stereotype.Component;

import com.stranger.payment.account.infrastructure.presistence.AccountBalanceProjectionEntity;
import com.stranger.payment.ledger.infrastructure.persistence.enums.LedgerAccountType;

import java.math.BigDecimal;

@Component
public class BalanceProjectionIntegrityValidator {

    public void validate(AccountBalanceProjectionEntity projection) {

        if (projection.getPostedBalance() == null
                || projection.getReservedBalance() == null) {
            throw new IllegalStateException(
                    "Balance projection contains null balances."
            );
        }

        if (projection.getReservedBalance()
                .compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalStateException(
                    "Reserved balance cannot be negative."
            );
        }

        if (projection.getLedgerAccount().getAccountType()
                == LedgerAccountType.CUSTOMER_WALLET) {

            if (projection.getPostedBalance()
                    .compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalStateException(
                        "Customer wallet balance cannot be negative."
                );
            }

            if (projection.getReservedBalance()
                    .compareTo(projection.getPostedBalance()) > 0) {
                throw new IllegalStateException(
                        "Reserved balance exceeds posted balance."
                );
            }
        }
    }
}