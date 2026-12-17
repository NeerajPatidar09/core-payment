package com.stranger.payment.messaging.infrastructure.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stranger.payment.ledger.api.response.LedgerPostedEvent;
import com.stranger.payment.messaging.application.InboxDuplicateCheckService;
import com.stranger.payment.messaging.application.InboxEventProcessingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class LedgerPostedEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(LedgerPostedEventConsumer.class);

    private final ObjectMapper objectMapper;
    private final InboxEventProcessingService processingService;
    private final InboxDuplicateCheckService duplicateCheckService;

    public LedgerPostedEventConsumer(
            ObjectMapper objectMapper,
            InboxEventProcessingService processingService,
            InboxDuplicateCheckService duplicateCheckService) {
        this.objectMapper = objectMapper;
        this.processingService = processingService;
        this.duplicateCheckService = duplicateCheckService;
    }

    @KafkaListener(topics = "stranger-pay.ledger.events", groupId = "stranger-pay-ledger-consumers")
    public void consume(String message) {

        final LedgerPostedEvent event;

        try {
            event = objectMapper.readValue(
                    message,
                    LedgerPostedEvent.class);
        } catch (Exception exception) {
            throw new IllegalArgumentException(
                    "Invalid ledger event payload",
                    exception);
        }

        if (event.eventId() == null || event.eventId().isBlank()) {
            throw new IllegalArgumentException(
                    "Ledger event is missing eventId");
        }

        if (!"LEDGER_TRANSACTION_POSTED".equals(event.eventType())) {
            throw new IllegalArgumentException(
                    "Unsupported ledger event type: " + event.eventType());
        }

        try {
            processingService.process(event);

            log.info(
                    "Ledger event processed. eventId={}",
                    event.eventId());

        } catch (DataIntegrityViolationException exception) {

            // The processing transaction has rolled back before this check.
            if (duplicateCheckService.isAlreadyProcessed(event.eventId())) {
                log.info(
                        "Duplicate ledger event ignored. eventId={}",
                        event.eventId());
                return;
            }

            throw exception;
        }
    }
}