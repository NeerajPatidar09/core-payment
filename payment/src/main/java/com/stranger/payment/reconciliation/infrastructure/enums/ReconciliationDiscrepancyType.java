package com.stranger.payment.reconciliation.infrastructure.enums;

public enum ReconciliationDiscrepancyType {
    ACCOUNT_BALANCE_MISMATCH,
    TRANSACTION_UNBALANCED,
    MISSING_BALANCE_PROJECTION,
    CURRENCY_MISMATCH,
    INVALID_LEDGER_ENTRY,
    NEGATIVE_CUSTOMER_WALLET_BALANCE
}
