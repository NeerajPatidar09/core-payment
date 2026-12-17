package com.stranger.payment.reconciliation.api;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.stranger.payment.reconciliation.api.request.ReconciliationApprovalDecisionRequest;
import com.stranger.payment.reconciliation.api.request.ReconciliationApprovalRequest;
import com.stranger.payment.reconciliation.application.ReconciliationApprovalService;

@RestController
@RequestMapping("/api/v1/ledger/reconciliation")
public class ReconciliationApprovalController {

        private final ReconciliationApprovalService service;

        public ReconciliationApprovalController(
                        ReconciliationApprovalService service) {
                this.service = service;
        }

        @PostMapping("/discrepancies/{discrepancyRef}/approval")
        @ResponseStatus(HttpStatus.CREATED)
        public ApprovalResponse requestApproval(
                        @PathVariable String discrepancyRef,
                        @Valid @RequestBody ReconciliationApprovalRequest request) {
                // Replace this temporary placeholder with the authenticated
                // employee reference from your security principal.
                String makerRef = authenticatedEmployeeRef();

                String approvalRef = service.requestApproval(
                                discrepancyRef,
                                makerRef,
                                request.approvalType(),
                                request.reason());

                return new ApprovalResponse(approvalRef, "PENDING");
        }

        @PostMapping("/approvals/{approvalRef}/approve")
        public void approve(
                        @PathVariable String approvalRef,
                        @Valid @RequestBody ReconciliationApprovalDecisionRequest request) {
                String checkerRef = authenticatedEmployeeRef();

                service.approve(
                                approvalRef,
                                checkerRef,
                                request.reason());
        }

        @PostMapping("/approvals/{approvalRef}/reject")
        public void reject(
                        @PathVariable String approvalRef,
                        @Valid @RequestBody ReconciliationApprovalDecisionRequest request) {
                String checkerRef = authenticatedEmployeeRef();

                service.reject(
                                approvalRef,
                                checkerRef,
                                request.reason());
        }

        private String authenticatedEmployeeRef() {
                throw new UnsupportedOperationException(
                                "Connect this method to your authenticated employee principal");
        }

        public record ApprovalResponse(
                        String approvalRef,
                        String status) {
        }
}