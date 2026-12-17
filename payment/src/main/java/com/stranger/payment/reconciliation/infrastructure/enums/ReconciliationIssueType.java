package com.stranger.payment.reconciliation.infrastructure.enums;

public enum ReconciliationIssueType {

    ACCOUNT_BALANCE_MISMATCH,
    TRANSACTION_UNBALANCED,
    MISSING_BALANCE_PROJECTION,
    CURRENCY_MISMATCH,
    INVALID_ACCOUNT_REFERENCE,
    NEGATIVE_CUSTOMER_WALLET_BALANCE
}
