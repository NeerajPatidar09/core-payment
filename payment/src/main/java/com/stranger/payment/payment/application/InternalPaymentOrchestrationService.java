package com.stranger.payment.payment.application;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.stranger.payment.ledger.application.LedgerPostingService;
import com.stranger.payment.ledger.application.LedgerReservationService;
import com.stranger.payment.payment.api.request.ProcessInternalPaymentCommand;
import com.stranger.payment.payment.infrastructure.persistence.PaymentEntity;
import com.stranger.payment.payment.infrastructure.persistence.enums.PaymentStatus;

@Service
public class InternalPaymentOrchestrationService {

    private final PaymentService paymentService;
    private final LedgerReservationService reservationService;
    private final LedgerPostingService ledgerPostingService;

    public InternalPaymentOrchestrationService(
            PaymentService paymentService,
            LedgerReservationService reservationService,
            LedgerPostingService ledgerPostingService
    ) {
        this.paymentService = paymentService;
        this.reservationService = reservationService;
        this.ledgerPostingService = ledgerPostingService;
    }

    // @Transactional
    // public PaymentEntity process(
    //         ProcessInternalPaymentCommand command
    // ) {

    //     // 1. Create or retrieve payment using payment idempotency.
    //     PaymentEntity payment =
    //             paymentService.createOrGet(command);

    //     // 2. Return an already completed payment.
    //     if (payment.getStatus() == PaymentStatus.COMPLETED) {
    //         return payment;
    //     }

    //     // 3. Reserve sender funds.
    //     if (payment.getStatus() == PaymentStatus.CREATED) {

    //         var reservation =
    //                 reservationService.reserveForPayment(payment);

    //         payment.markReserved(
    //                 reservation.getReservationRef()
    //         );

    //         paymentService.save(payment);
    //     }

    //     // 4. Start processing.
    //     if (payment.getStatus() == PaymentStatus.RESERVED) {

    //         payment.markProcessing();
    //         paymentService.save(payment);
    //     }

    //     // 5. Post double-entry ledger transaction.
    //     if (payment.getStatus() == PaymentStatus.PROCESSING) {

    //         var ledgerTransaction =
    //                 ledgerPostingService.postInternalTransfer(payment);

    //         // 6. Mark payment completed.
    //         payment.markCompleted(
    //                 ledgerTransaction.getLedgerTransactionRef()
    //         );

    //         paymentService.save(payment);
    //     }

    //     return payment;
    // }
}