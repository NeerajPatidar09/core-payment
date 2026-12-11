package com.stranger.payment.messaging.outbox;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.stranger.payment.account.infrastructure.presistence.OutboxEventEntity;
import com.stranger.payment.account.infrastructure.presistence.repository.OutboxEventRepository;
import java.time.Instant;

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
        repository.save(event);
    }

    @Transactional
    public void scheduleRetry(String eventId,String publisherId,Instant nextAttempt,String error) {
        OutboxEventEntity event = getLockedEvent(eventId);
        event.scheduleRetry(publisherId,nextAttempt,sanitize(error));
        repository.save(event);
    }

    @Transactional
    public void markFailed(String eventId,String publisherId,String error) {
        OutboxEventEntity event = getLockedEvent(eventId);
        event.markFailed(publisherId,sanitize(error));
        repository.save(event);
    }

    private OutboxEventEntity getLockedEvent(String eventId) {
        return repository.findByEventIdForUpdate(eventId).orElseThrow(() -> new IllegalStateException("Outbox event not found: " + eventId));
    }

    private String sanitize(String error) {
        if (error == null || error.isBlank()) {return "Unknown publishing error";}

        // Avoid storing large exception messages or sensitive payload data.
        return error.length() > 500 ? error.substring(0, 500) : error;
    }
}
