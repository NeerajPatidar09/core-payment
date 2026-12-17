package com.stranger.payment.ledger.api.response;

import java.math.BigDecimal;
import java.time.Instant;

public record LedgerPostedEvent(
        String eventId,
        String eventType,
        Integer eventVersion,
        Instant occurredAt,
        String ledgerTransactionRef,
        String paymentRef,
        BigDecimal amount,
        String currency
) {
}