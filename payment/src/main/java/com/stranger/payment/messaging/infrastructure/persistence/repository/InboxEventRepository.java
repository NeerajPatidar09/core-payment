package com.stranger.payment.messaging.infrastructure.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.stranger.payment.messaging.infrastructure.persistence.InboxEventEntity;

public interface InboxEventRepository extends JpaRepository<InboxEventEntity, Long> {
        boolean existsByEventIdAndConsumerName(String eventId, String consumerName);
}