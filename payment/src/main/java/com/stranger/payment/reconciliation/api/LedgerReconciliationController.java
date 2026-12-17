package com.stranger.payment.reconciliation.api;

import org.springframework.web.bind.annotation.*;

import com.stranger.payment.reconciliation.api.response.AccountReconciliationResult;
import com.stranger.payment.reconciliation.application.LedgerReconciliationService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/ledger/reconciliation/accounts")
public class LedgerReconciliationController {

    private final LedgerReconciliationService service;

    public LedgerReconciliationController(LedgerReconciliationService service) {
        this.service = service;
    }

    @GetMapping("/{accountRef}")
    public AccountReconciliationResult reconcileAccount(@PathVariable String accountRef) {
        return service.reconcileAccount(accountRef);
    }

    @GetMapping
    public List<AccountReconciliationResult> reconcileAll() {
        return service.reconcileAllAccounts();
    }
}