package com.stranger.payment.messaging.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "inbox_events", uniqueConstraints = {
        @UniqueConstraint(name = "uk_inbox_consumer_event", columnNames = { "consumer_name", "event_id" })
})
public class InboxEventEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, length = 100)
    private String eventId;

    @Column(name = "event_type", nullable = false, length = 100)
    private String eventType;

    @Column(name = "consumer_name", nullable = false, length = 100)
    private String consumerName;

    @Column(name = "processed_at", nullable = false)
    private Instant processedAt;

    protected InboxEventEntity() {
    }

    private InboxEventEntity(
            String eventId,
            String eventType,
            String consumerName) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.consumerName = consumerName;
        this.processedAt = Instant.now();
    }

    public static InboxEventEntity create(
            String eventId,
            String eventType,
            String consumerName) {
        return new InboxEventEntity(
                eventId,
                eventType,
                consumerName);
    }

    public String getEventId() {
        return eventId;
    }
}