package com.stranger.payment.messaging.application;

package com.stranger.payment.messaging.application;

import com.stranger.payment.messaging.infrastructure.persistence.repository.InboxEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InboxDuplicateCheckService {

    private static final String CONSUMER_NAME =
            "ledger-posted-consumer";

    private final InboxEventRepository repository;

    public InboxDuplicateCheckService(
            InboxEventRepository repository
    ) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public boolean isAlreadyProcessed(String eventId) {
        return repository.existsByEventIdAndConsumerName(
                eventId,
                CONSUMER_NAME
        );
    }
}