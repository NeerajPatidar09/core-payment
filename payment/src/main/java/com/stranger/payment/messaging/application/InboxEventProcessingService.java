package com.stranger.payment.messaging.application;

import com.stranger.payment.ledger.api.response.LedgerPostedEvent;
import com.stranger.payment.messaging.infrastructure.persistence.InboxEventEntity;
import com.stranger.payment.messaging.infrastructure.persistence.repository.InboxEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InboxEventProcessingService {

    private static final String CONSUMER_NAME = "ledger-posted-consumer";

    private final InboxEventRepository inboxRepository;
    private final LedgerPostedEventHandler eventHandler;

    public InboxEventProcessingService(
            InboxEventRepository inboxRepository,
            LedgerPostedEventHandler eventHandler) {
        this.inboxRepository = inboxRepository;
        this.eventHandler = eventHandler;
    }

    @Transactional
    public void process(LedgerPostedEvent event) {

        if (inboxRepository.existsByEventIdAndConsumerName(
                event.eventId(),
                CONSUMER_NAME)) {
            return;
        }

        InboxEventEntity inboxEvent = InboxEventEntity.create(
                event.eventId(),
                event.eventType(),
                CONSUMER_NAME);

        inboxRepository.saveAndFlush(inboxEvent);

        // Must execute in this same database transaction.
        eventHandler.handle(event);
    }
}