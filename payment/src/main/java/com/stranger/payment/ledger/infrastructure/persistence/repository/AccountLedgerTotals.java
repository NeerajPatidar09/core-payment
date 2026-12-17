package com.stranger.payment.ledger.infrastructure.persistence.repository;

import java.math.BigDecimal;

public interface AccountLedgerTotals {

    BigDecimal getTotalDebit();

    BigDecimal getTotalCredit();
}