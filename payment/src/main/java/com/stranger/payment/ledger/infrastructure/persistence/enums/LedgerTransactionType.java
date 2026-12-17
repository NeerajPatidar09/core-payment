package com.stranger.payment.ledger.infrastructure.persistence.enums;

public enum LedgerTransactionType {
    WALLET_TRANSFER,
    WALLET_FUNDING,
    WALLET_WITHDRAWAL,
    PAYMENT_REVERSAL,
    PAYMENT_REFUND,
    FEE_CHARGE
}