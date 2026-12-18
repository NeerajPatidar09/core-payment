package com.stranger.payment.ledger.application;

import com.stranger.payment.ledger.api.exception.IdempotencyConflictException;
import com.stranger.payment.ledger.application.command.ReserveFundsCommand;
import com.stranger.payment.ledger.infrastructure.persistence.LedgerReservationEntity;

import org.springframework.stereotype.Service;

@Service
public class ReservationIdempotencyService {

    public LedgerReservationEntity validateAndReturnExisting(
            LedgerReservationEntity existing,
            ReserveFundsCommand command
    ) {
        boolean sameRequest =
                existing.getLedgerAccount()
                        .getLedgerAccountRef()
                        .equals(command.accountRef())
                && existing.getPaymentRef().equals(command.paymentRef())
                && existing.getAmount().compareTo(command.amount()) == 0
                && existing.getCurrency().equals(command.currency());

        if (!sameRequest) {
            throw new IdempotencyConflictException(
                    "Idempotency key has already been used with a different request."
            );
        }

        return existing;
    }
}