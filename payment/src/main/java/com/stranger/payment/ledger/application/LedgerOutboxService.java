package com.stranger.payment.ledger.application;

import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.ObjectMapper;

import com.stranger.payment.account.infrastructure.presistence.OutboxEventEntity;
import com.stranger.payment.account.infrastructure.presistence.repository.OutboxEventRepository;
import com.stranger.payment.ledger.api.response.LedgerPostedEvent;
import com.stranger.payment.ledger.infrastructure.persistence.LedgerTransactionEntity;

@Service
public class LedgerOutboxService {

    private static final String TOPIC = "stranger-pay.ledger.events";

    private final OutboxEventRepository outboxRepository;
    private final ObjectMapper objectMapper;

    public LedgerOutboxService(
            OutboxEventRepository outboxRepository,
            ObjectMapper objectMapper) {
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void createLedgerPostedEvent(
            LedgerTransactionEntity transaction) {

        String eventId = UUID.randomUUID().toString();

        LedgerPostedEvent event = new LedgerPostedEvent(
                eventId,
                "LEDGER_TRANSACTION_POSTED",
                1,
                Instant.now(),
                transaction.getLedgerTransactionRef(),
                transaction.getPaymentRef(),
                transaction.getAmount(),
                transaction.getCurrency()
        );

        var payload = objectMapper.valueToTree(event);

        OutboxEventEntity outboxEvent = OutboxEventEntity.create(
                eventId,
                "LEDGER_TRANSACTION",
                transaction.getLedgerTransactionRef(),
                "LEDGER_TRANSACTION_POSTED",
                1,
                TOPIC,
                payload
        );

        outboxRepository.save(outboxEvent);
    }
}
