package com.stranger.payment.authentication.application;

import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.stranger.payment.authentication.infrastructure.persistence.CustomerSessionEntity;
import com.stranger.payment.authentication.infrastructure.persistence.enums.CustomerDeviceStatus;
import com.stranger.payment.authentication.infrastructure.persistence.enums.CustomerIdentityStatus;
import com.stranger.payment.authentication.infrastructure.persistence.enums.CustomerSessionStatus;
import com.stranger.payment.authentication.infrastructure.persistence.repository.CustomerSessionRepository;

@Service
public class CustomerSessionValidationServiceImpl
        implements CustomerSessionValidationService {

    private final CustomerSessionRepository sessionRepository;

    public CustomerSessionValidationServiceImpl(
            CustomerSessionRepository sessionRepository) {
        this.sessionRepository = sessionRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isSessionActive(
            String sessionRef,
            String identityRef,
            String customerRef) {

        if (sessionRef == null || identityRef == null || customerRef == null) {
            return false;
        }

        CustomerSessionEntity session =
                sessionRepository.findForValidation(sessionRef)
                        .orElse(null);

        if (session == null) {
            return false;
        }

        Instant now = Instant.now();

        // Validate session status and expiry.
        if (session.getStatus() != CustomerSessionStatus.ACTIVE
                || !session.getExpiresAt().isAfter(now)) {
            return false;
        }

        var identity = session.getCustomerIdentity();
        var device = session.getDevice();

        // Validate JWT identity and FTS customer reference.
        if (!identityRef.equals(identity.getIdentityRef())
                || !customerRef.equals(identity.getFtsCustomerRef())) {
            return false;
        }

        // Validate customer identity status.
        if (identity.getStatus() != CustomerIdentityStatus.ACTIVE) {
            return false;
        }

        // Validate device status.
        if (device.getStatus() != CustomerDeviceStatus.ACTIVE) {
            return false;
        }

        // Ensure the device belongs to the same customer identity.
        if (!identity.getId().equals(
                device.getCustomerIdentity().getId())) {
            return false;
        }

        return true;
    }
}
