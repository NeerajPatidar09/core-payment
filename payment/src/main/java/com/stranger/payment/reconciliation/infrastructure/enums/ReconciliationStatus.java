package com.stranger.payment.reconciliation.infrastructure.enums;

public enum ReconciliationStatus {

    MATCHED,
    MISMATCHED,
    MISSING_PROJECTION,
    INVALID_LEDGER,
    FAILED
}