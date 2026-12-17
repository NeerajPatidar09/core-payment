package com.stranger.payment.reconciliation.api;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.stranger.payment.reconciliation.application.ReconciliationRunService;

@RestController
@RequestMapping("/api/v1/ledger/reconciliation-runs")
public class ReconciliationRunController {

    private final ReconciliationRunService runService;

    public ReconciliationRunController(
            ReconciliationRunService runService) {
        this.runService = runService;
    }

    @PostMapping("/accounts")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ReconciliationRunResponse execute() {

        String runRef = runService.executeAccountReconciliation();

        return new ReconciliationRunResponse(
                runRef,
                "Reconciliation run completed or completed with issues");
    }

    public record ReconciliationRunResponse(
            String runRef,
            String message) {
    }
}