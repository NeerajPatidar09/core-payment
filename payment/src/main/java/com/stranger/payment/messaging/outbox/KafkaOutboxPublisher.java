package com.stranger.payment.messaging.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Component
public class KafkaOutboxPublisher {

    private static final Logger log =
            LoggerFactory.getLogger(KafkaOutboxPublisher.class);

    private static final int MAX_ATTEMPTS = 10;
    private static final long BASE_DELAY_SECONDS = 2;
    private static final long MAX_DELAY_SECONDS = 900;

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final OutboxClaimService claimService;
    private final OutboxStateService stateService;

    // Unique identity for this running application instance.
    private final String publisherId = UUID.randomUUID().toString();

    public KafkaOutboxPublisher(
            KafkaTemplate<String, String> kafkaTemplate,
            OutboxClaimService claimService,
            OutboxStateService stateService
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.claimService = claimService;
        this.stateService = stateService;
    }

    @Scheduled(
            fixedDelayString = "${stranger-pay.outbox.poll-interval-ms:1000}"
    )
    public void publishPendingEvents() {

        List<OutboxMessage> messages;

        try {
            messages = claimService.claimBatch(publisherId);
        } catch (Exception exception) {
            log.error("Unable to claim outbox events", exception);
            return;
        }

        for (OutboxMessage message : messages) {
            publishOne(message);
        }
    }

    private void publishOne(OutboxMessage message) {

        try {
            kafkaTemplate.send(
                    message.topic(),
                    message.aggregateRef(),
                    message.payload()
            ).get(10, TimeUnit.SECONDS);

            stateService.markPublished(
                    message.eventId(),
                    publisherId
            );

            log.info(
                    "Outbox event published. eventId={}, topic={}",
                    message.eventId(),
                    message.topic()
            );

        } catch (Exception exception) {

            handleFailure(message, exception);
        }
    }

    private void handleFailure(
            OutboxMessage message,
            Exception exception
    ) {
        String error = exception.getClass().getSimpleName()
                + ": " + exception.getMessage();

        try {
            if (message.retryCount() + 1 >= MAX_ATTEMPTS) {

                stateService.markFailed(
                        message.eventId(),
                        publisherId,
                        error
                );

                log.error(
                        "Outbox event permanently failed. eventId={}",
                        message.eventId()
                );

            } else {

                Instant nextAttempt = Instant.now()
                        .plusSeconds(calculateBackoff(message.retryCount()));

                stateService.scheduleRetry(
                        message.eventId(),
                        publisherId,
                        nextAttempt,
                        error
                );

                log.warn(
                        "Outbox event scheduled for retry. eventId={}, nextAttempt={}",
                        message.eventId(),
                        nextAttempt
                );
            }

        } catch (Exception stateException) {
            // The lease may have expired or another publisher may own the event.
            log.error(
                    "Could not update outbox state. eventId={}",
                    message.eventId(),
                    stateException
            );
        }
    }

    private long calculateBackoff(int retryCount) {

        int exponent = Math.min(retryCount, 20);

        long delay = Math.min(
                BASE_DELAY_SECONDS * (1L << exponent),
                MAX_DELAY_SECONDS
        );

        // Add up to 25% jitter to avoid synchronized retry storms.
        long jitter = (long) (Math.random() * Math.max(1, delay / 4));

        return Math.min(delay + jitter, MAX_DELAY_SECONDS);
    }
}
