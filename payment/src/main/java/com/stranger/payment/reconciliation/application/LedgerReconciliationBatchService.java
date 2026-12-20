package com.stranger.payment.reconciliation.application;


import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.stranger.payment.ledger.infrastructure.persistence.LedgerAccountEntity;
import com.stranger.payment.ledger.infrastructure.persistence.repository.LedgerAccountRepository;

@Service
public class LedgerReconciliationBatchService {

    private final LedgerAccountRepository accountRepository;
    private final LedgerReconciliationService reconciliationService;

    public LedgerReconciliationBatchService(
            LedgerAccountRepository accountRepository,
            LedgerReconciliationService reconciliationService
    ) {
        this.accountRepository = accountRepository;
        this.reconciliationService = reconciliationService;
    }

    @Transactional(
            readOnly = true,
            isolation = Isolation.REPEATABLE_READ
    )
    public BatchResult reconcileBatch(
            int pageNumber,
            int batchSize
    ) {

        if (pageNumber < 0 || batchSize < 1 || batchSize > 500) {
            throw new IllegalArgumentException(
                    "Invalid reconciliation batch parameters."
            );
        }

        Page<LedgerAccountEntity> accounts =
                accountRepository.findAllByOrderByIdAsc(
                        PageRequest.of(pageNumber, batchSize)
                );

        int processed = 0;
        int failed = 0;

        for (LedgerAccountEntity account : accounts.getContent()) {
            try {
                reconciliationService.reconcileAccount(
                        account.getLedgerAccountRef()
                );
                processed++;
            } catch (Exception exception) {
                failed++;
            }
        }

        return new BatchResult(
                pageNumber,
                processed,
                failed,
                accounts.hasNext()
        );
    }

    public record BatchResult(
            int pageNumber,
            int processed,
            int failed,
            boolean hasNext
    ) {}
}
