package com.stranger.payment.messaging.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.stranger.payment.ledger.api.response.LedgerPostedEvent;

@Component
public class LedgerPostedEventHandler {

    private static final Logger log = LoggerFactory.getLogger(LedgerPostedEventHandler.class);

    public void handle(LedgerPostedEvent event) {

        // Add actual downstream business effects here.
        // Do not post the same ledger entries again.
        // Do not modify the ledger balance projection.

        log.info(
                "Ledger posted event received. transactionRef={}, paymentRef={}",
                event.ledgerTransactionRef(),
                event.paymentRef());
    }
}