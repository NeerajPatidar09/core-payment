package com.stranger.payment.authentication.application;

import com.stranger.payment.authentication.infrastructure.persistence.CustomerDeviceEntity;
import com.stranger.payment.authentication.infrastructure.persistence.CustomerIdentityEntity;
import com.stranger.payment.authentication.infrastructure.persistence.CustomerSessionEntity;
import com.stranger.payment.authentication.infrastructure.persistence.enums.CustomerDeviceStatus;
import com.stranger.payment.authentication.infrastructure.persistence.enums.CustomerIdentityStatus;
import com.stranger.payment.authentication.infrastructure.persistence.enums.CustomerSessionStatus;
import com.stranger.payment.authentication.infrastructure.persistence.repository.CustomerSessionRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class CustomerSessionService {

    private final CustomerSessionRepository repository;

    public CustomerSessionService(CustomerSessionRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public CustomerSessionEntity createSession(
            CustomerIdentityEntity identity,
            CustomerDeviceEntity device
    ) {

        if (identity.getStatus() != CustomerIdentityStatus.ACTIVE) {
            throw new IllegalStateException("Customer is not active.");
        }

        if (device.getStatus() != CustomerDeviceStatus.ACTIVE) {
            throw new IllegalStateException("Device is not active.");
        }

        if (!device.getCustomerIdentity().getId().equals(identity.getId())) {
            throw new IllegalArgumentException(
                    "Device does not belong to customer."
            );
        }

        Instant now = Instant.now();

        // Absolute session lifetime: 30 days.
        Instant expiry = now.plusSeconds(30L * 24 * 60 * 60);

        CustomerSessionEntity session =
                CustomerSessionEntity.create(
                        UUID.randomUUID().toString(),
                        identity,
                        device,
                        expiry
                );

        return repository.save(session);
    }

    @Transactional(readOnly = true)
    public CustomerSessionEntity getActiveSession(String sessionRef) {

        CustomerSessionEntity session = repository
                .findBySessionRefForUpdate(sessionRef)
                .orElseThrow(() ->
                        new IllegalArgumentException("Session not found."));

        if (session.getStatus() != CustomerSessionStatus.ACTIVE
                || !session.getExpiresAt().isAfter(Instant.now())) {
            throw new IllegalStateException("Session is not active.");
        }

        if (session.getDevice().getStatus()
                != CustomerDeviceStatus.ACTIVE
                || session.getCustomerIdentity().getStatus()
                != CustomerIdentityStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Customer or device is not active."
            );
        }

        return session;
    }
}