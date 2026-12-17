package com.stranger.payment.messaging.outbox;

public record OutboxMessage(String eventId, String topic, String aggregateRef, String payload, int retryCount) {
}