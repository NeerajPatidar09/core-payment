package com.stranger.payment.payment.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaymentRepository
        extends JpaRepository<PaymentEntity, Long> {

    Optional<PaymentEntity> findByCustomerRefAndIdempotencyKey(
            String customerRef,
            String idempotencyKey
    );

    Optional<PaymentEntity> findByPaymentRef(String paymentRef);
}