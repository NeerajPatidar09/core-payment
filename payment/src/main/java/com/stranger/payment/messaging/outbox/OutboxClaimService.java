package com.stranger.payment.messaging.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stranger.payment.account.infrastructure.presistence.OutboxEventEntity;
import com.stranger.payment.account.infrastructure.presistence.repository.OutboxEventRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
public class OutboxClaimService {

    private final OutboxEventRepository repository;
    private final ObjectMapper objectMapper;

    @Value("${stranger-pay.outbox.batch-size:50}")
    private int batchSize;

    @Value("${stranger-pay.outbox.lease-seconds:60}")
    private long leaseSeconds;

    public OutboxClaimService(
            OutboxEventRepository repository,
            ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public List<OutboxMessage> claimBatch(String publisherId) {
        Instant now = Instant.now();
        Instant leaseExpiry = now.plus(leaseSeconds, ChronoUnit.SECONDS);
        List<OutboxEventEntity> events = repository.claimableEvents(now, batchSize);
        return events.stream().map(event -> {
            event.claim(publisherId, leaseExpiry);
            try {
                return new OutboxMessage(event.getEventId(), event.getTopic(), event.getAggregateRef(),
                        objectMapper.writeValueAsString(event.getPayload()), event.getRetryCount());
            } catch (JsonProcessingException exception) {
                throw new IllegalStateException("Unable to serialize outbox event: " + event.getEventId(), exception);
            }
        }).toList();
    }

    public String createPublisherId() {
        return UUID.randomUUID().toString();
    }
}