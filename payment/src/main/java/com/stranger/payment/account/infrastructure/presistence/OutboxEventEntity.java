package com.stranger.payment.account.infrastructure.presistence;

import java.time.Instant;
import java.util.Objects;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import tools.jackson.databind.JsonNode;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.stranger.payment.account.infrastructure.presistence.enums.OutboxStatus;

@Entity
@Table(name = "outbox_events", uniqueConstraints = {
        @UniqueConstraint(name = "uk_outbox_event_id", columnNames = "event_id")
}, indexes = {
        @Index(name = "idx_outbox_status_retry", columnList = "status, next_attempt_at, created_at"),
        @Index(name = "idx_outbox_aggregate", columnList = "aggregate_type, aggregate_ref")
})
public class OutboxEventEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, length = 64, updatable = false)
    private String eventId;

    @Column(name = "aggregate_type", nullable = false, length = 50)
    private String aggregateType;

    @Column(name = "aggregate_ref", nullable = false, length = 64)
    private String aggregateRef;

    @Column(name = "event_type", nullable = false, length = 100)
    private String eventType;

    @Column(name = "event_version", nullable = false)
    private Integer eventVersion;

    @Column(name = "topic", nullable = false, length = 150)
    private String topic;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", nullable = false, columnDefinition = "json")
    private JsonNode payload;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private OutboxStatus status;

    @Column(name = "retry_count", nullable = false)
    private Integer retryCount;

    @Column(name = "next_attempt_at")
    private Instant nextAttemptAt;

    @Column(name = "locked_by", length = 100)
    private String lockedBy;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "last_error", length = 500)
    private String lastError;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    protected OutboxEventEntity() {
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();

        if (this.status == null) {
            this.status = OutboxStatus.PENDING;
        }

        if (this.retryCount == null) {
            this.retryCount = 0;
        }

        if (this.nextAttemptAt == null) {
            this.nextAttemptAt = this.createdAt;
        }
    }

    public static OutboxEventEntity create(
            String eventId,
            String aggregateType,
            String aggregateRef,
            String eventType,
            Integer eventVersion,
            String topic,
            JsonNode payload) {

        if (eventId == null || eventId.isBlank()
                || aggregateType == null || aggregateType.isBlank()
                || aggregateRef == null || aggregateRef.isBlank()
                || eventType == null || eventType.isBlank()
                || topic == null || topic.isBlank()) {
            throw new IllegalArgumentException(
                    "Outbox event identifiers and topic are required");
        }

        if (eventVersion == null || eventVersion < 1) {
            throw new IllegalArgumentException(
                    "Event version must be positive");
        }

        Objects.requireNonNull(payload, "Event payload is required");

        if (!payload.isObject()) {
            throw new IllegalArgumentException(
                    "Event payload must be a JSON object");
        }

        OutboxEventEntity event = new OutboxEventEntity();

        event.eventId = eventId;
        event.aggregateType = aggregateType;
        event.aggregateRef = aggregateRef;
        event.eventType = eventType;
        event.eventVersion = eventVersion;
        event.topic = topic;
        event.payload = payload.deepCopy();
        event.status = OutboxStatus.PENDING;
        event.retryCount = 0;

        return event;
    }

    public void claim(String publisherId, Instant leaseExpiry) {

        if (this.status != OutboxStatus.PENDING
                && !(this.status == OutboxStatus.IN_PROGRESS
                        && this.lockedUntil != null
                        && !this.lockedUntil.isAfter(Instant.now()))) {
            throw new IllegalStateException(
                    "Outbox event is not available for claiming");
        }

        if (publisherId == null || publisherId.isBlank()
                || leaseExpiry == null
                || !leaseExpiry.isAfter(Instant.now())) {
            throw new IllegalArgumentException(
                    "Invalid publisher lease");
        }

        this.status = OutboxStatus.IN_PROGRESS;
        this.lockedBy = publisherId;
        this.lockedUntil = leaseExpiry;
    }

    public void markPublished(String publisherId) {

        validateOwnership(publisherId);
        assertValidLease(publisherId, Instant.now());
        this.status = OutboxStatus.PUBLISHED;
        this.publishedAt = Instant.now();
        this.lockedBy = null;
        this.lockedUntil = null;
        this.lastError = null;
    }

    private void assertValidLease(String publisherId, Instant now) {

    if (lockedBy == null || !lockedBy.equals(publisherId)) {
        throw new IllegalStateException(
                "Outbox event is not owned by this publisher"
        );
    }

    if (lockedUntil == null || !lockedUntil.isAfter(now)) {
        throw new IllegalStateException(
                "Outbox event lease has expired"
        );
    }
}

    public void scheduleRetry(
            String publisherId,
            Instant nextAttempt,
            String error) {

        validateOwnership(publisherId);

        if (nextAttempt == null
                || !nextAttempt.isAfter(Instant.now())) {
            throw new IllegalArgumentException(
                    "Retry time must be in the future");
        }

        this.retryCount++;
        this.nextAttemptAt = nextAttempt;
        this.lastError = sanitizeError(error);
        this.status = OutboxStatus.PENDING;
        this.lockedBy = null;
        this.lockedUntil = null;
    }

    public void markFailed(String publisherId, String error) {

        validateOwnership(publisherId);

        this.retryCount++;
        this.lastError = sanitizeError(error);
        this.status = OutboxStatus.FAILED;
        this.lockedBy = null;
        this.lockedUntil = null;
    }

    private void validateOwnership(String publisherId) {

        if (this.status != OutboxStatus.IN_PROGRESS
                || publisherId == null
                || !publisherId.equals(this.lockedBy)) {
            throw new IllegalStateException(
                    "Publisher does not own this outbox event");
        }
    }

    private String sanitizeError(String error) {

        if (error == null || error.isBlank()) {
            return "Unspecified publishing failure";
        }

        // Avoid persisting arbitrarily large exception messages.
        String sanitized = error.replaceAll(
                "[\\r\\n\\t]",
                " ");

        return sanitized.substring(
                0,
                Math.min(sanitized.length(), 500));
    }

    public Long getId() {
        return id;
    }

    public String getEventId() {
        return eventId;
    }

    public String getAggregateType() {
        return aggregateType;
    }

    public String getAggregateRef() {
        return aggregateRef;
    }

    public String getEventType() {
        return eventType;
    }

    public Integer getEventVersion() {
        return eventVersion;
    }

    public String getTopic() {
        return topic;
    }

    public JsonNode getPayload() {
        return payload;
    }

    public OutboxStatus getStatus() {
        return status;
    }

    public Integer getRetryCount() {
        return retryCount;
    }

    public Instant getNextAttemptAt() {
        return nextAttemptAt;
    }

    public String getLockedBy() {
        return lockedBy;
    }

    public Instant getLockedUntil() {
        return lockedUntil;
    }

    public String getLastError() {
        return lastError;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }
}
