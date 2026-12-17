
package com.stranger.payment.messaging.outbox;

import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.stranger.payment.account.infrastructure.presistence.OutboxEventEntity;
import com.stranger.payment.account.infrastructure.presistence.repository.OutboxEventRepository;

@Service
public class OutboxStateService {

    private final OutboxEventRepository repository;

    public OutboxStateService(OutboxEventRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void markPublished(String eventId, String publisherId) {
        OutboxEventEntity event = getLockedEvent(eventId);
        event.markPublished(publisherId);
    }

    @Transactional
    public void scheduleRetry(
            String eventId,
            String publisherId,
            Instant nextAttempt,
            String error) {

        OutboxEventEntity event = getLockedEvent(eventId);
        event.scheduleRetry(publisherId, nextAttempt, sanitize(error));
    }

    @Transactional
    public void markFailed(
            String eventId,
            String publisherId,
            String error) {

        OutboxEventEntity event = getLockedEvent(eventId);
        event.markFailed(publisherId, sanitize(error));
    }

    private OutboxEventEntity getLockedEvent(String eventId) {
        return repository.findByEventIdForUpdate(eventId)
                .orElseThrow(() -> new IllegalStateException(
                        "Outbox event not found: " + eventId));
    }

    private String sanitize(String error) {
        if (error == null || error.isBlank()) {
            return "Unknown publishing error";
        }

        String sanitized = error.replaceAll("[\\r\\n\\t]", " ");

        return sanitized.substring(
                0,
                Math.min(sanitized.length(), 500));
    }
}
