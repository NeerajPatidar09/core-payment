package com.stranger.payment.reconciliation.infrastructure.persistence;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

import com.stranger.payment.reconciliation.infrastructure.enums.ReconciliationRunStatus;

@Entity
@Table(name = "reconciliation_runs", indexes = {
        @Index(name = "idx_reconciliation_run_created", columnList = "started_at")
})
public class ReconciliationRunEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "run_ref", nullable = false, unique = true, length = 100)
    private String runRef;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private ReconciliationRunStatus status;

    @Column(name = "total_accounts", nullable = false)
    private long totalAccounts;

    @Column(name = "matched_accounts", nullable = false)
    private long matchedAccounts;

    @Column(name = "mismatched_accounts", nullable = false)
    private long mismatchedAccounts;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    @Column(name = "last_processed_account_id")
    private Long lastProcessedAccountId;

    @Column(name = "processed_accounts", nullable = false)
    private long processedAccounts = 0;

    @Column(name = "failed_accounts", nullable = false)
    private long failedAccounts = 0;

    @Column(name = "lease_owner", length = 100)
    private String leaseOwner;

    @Column(name = "lease_until")
    private Instant leaseUntil;

    @Version
    private Long version;

    protected ReconciliationRunEntity() {
    }

    public static ReconciliationRunEntity start() {
        ReconciliationRunEntity run = new ReconciliationRunEntity();
        run.runRef = "REC-" + UUID.randomUUID();
        run.status = ReconciliationRunStatus.RUNNING;
        run.startedAt = Instant.now();
        return run;
    }

    public void complete(
            long total,
            long matched,
            long mismatched) {
        this.totalAccounts = total;
        this.matchedAccounts = matched;
        this.mismatchedAccounts = mismatched;
        this.status = mismatched > 0
                ? ReconciliationRunStatus.COMPLETED_WITH_ISSUES
                : ReconciliationRunStatus.COMPLETED;
        this.completedAt = Instant.now();
    }

    public void fail(String reason) {
        this.status = ReconciliationRunStatus.FAILED;
        this.failureReason = reason == null
                ? "Unknown reconciliation failure"
                : reason.substring(0, Math.min(reason.length(), 500));
        this.completedAt = Instant.now();
    }

    public void acquireLease(String workerId, Instant now, Instant leaseExpiry) {

    boolean leaseAvailable =
            leaseUntil == null || !leaseUntil.isAfter(now);

    boolean sameWorker =
            workerId.equals(leaseOwner);

    if (!leaseAvailable && !sameWorker) {
        throw new IllegalStateException(
                "Reconciliation run is owned by another worker."
        );
    }

    if (status != ReconciliationRunStatus.RUNNING) {
        throw new IllegalStateException(
                "Only running reconciliation can acquire a lease."
        );
    }

    this.leaseOwner = workerId;
    this.leaseUntil = leaseExpiry;
}

public void renewLease(
        String workerId,
        Instant now,
        Instant leaseExpiry
) {
    if (!workerId.equals(leaseOwner)
            || leaseUntil == null
            || !leaseUntil.isAfter(now)) {
        throw new IllegalStateException("Worker lease is invalid.");
    }

    this.leaseUntil = leaseExpiry;
}

public void releaseLease(String workerId) {
    if (!workerId.equals(leaseOwner)) {
        throw new IllegalStateException("Worker does not own this run.");
    }

    this.leaseOwner = null;
    this.leaseUntil = null;
}

public void updateProgress(
        Long lastAccountId,
        long processed,
        long failed
) {
    if (lastAccountId == null || lastAccountId <= 0) {
        throw new IllegalArgumentException("Invalid checkpoint.");
    }

    this.lastProcessedAccountId = lastAccountId;
    this.processedAccounts += processed;
    this.failedAccounts += failed;
}

    public Long getId() {
        return id;
    }

    public String getRunRef() {
        return runRef;
    }

    public ReconciliationRunStatus getStatus() {
        return status;
    }

    public long getTotalAccounts() {
        return totalAccounts;
    }

    public long getMatchedAccounts() {
        return matchedAccounts;
    }

    public long getMismatchedAccounts() {
        return mismatchedAccounts;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }
}
