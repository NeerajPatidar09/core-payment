package com.stranger.payment.payment.application;

import org.springframework.stereotype.Component;

import com.stranger.payment.payment.infrastructure.persistence.enums.PaymentStatus;

import java.util.Map;
import java.util.Set;

@Component
public class PaymentStateTransitionValidator {

    private static final Map<PaymentStatus, Set<PaymentStatus>> TRANSITIONS =
            Map.of(
                PaymentStatus.CREATED,
                Set.of(PaymentStatus.RESERVED, PaymentStatus.FAILED,
                       PaymentStatus.CANCELLED),

                PaymentStatus.RESERVED,
                Set.of(PaymentStatus.PROCESSING, PaymentStatus.FAILED,
                       PaymentStatus.CANCELLED,
                       PaymentStatus.REQUIRES_REVIEW),

                PaymentStatus.PROCESSING,
                Set.of(PaymentStatus.COMPLETED, PaymentStatus.FAILED,
                       PaymentStatus.REQUIRES_REVIEW),

                PaymentStatus.REQUIRES_REVIEW,
                Set.of(PaymentStatus.COMPLETED, PaymentStatus.FAILED),
                PaymentStatus.COMPLETED,Set.of(),
                PaymentStatus.FAILED,Set.of(),
                PaymentStatus.CANCELLED,Set.of()
            );

    public void validate(PaymentStatus current,PaymentStatus next) {
        if (!TRANSITIONS.getOrDefault(current, Set.of()).contains(next)) {
            throw new IllegalStateException("Invalid payment transition: "+ current + " -> " + next);
        }
    }
}
