package com.stranger.payment.authentication.application;

import com.stranger.payment.authentication.infrastructure.persistence.enums.CustomerDeviceStatus;
import com.stranger.payment.authentication.infrastructure.persistence.enums.CustomerSessionStatus;
import com.stranger.payment.authentication.infrastructure.persistence.repository.CustomerDeviceRepository;
import com.stranger.payment.authentication.infrastructure.persistence.repository.CustomerSessionRepository;
import com.stranger.payment.authentication.infrastructure.persistence.repository.RefreshTokenRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerDeviceRevocationService {

    private final CustomerDeviceRepository deviceRepository;
    private final CustomerSessionRepository sessionRepository;
    private final RefreshTokenRepository refreshTokenRepository;

    public CustomerDeviceRevocationService(
            CustomerDeviceRepository deviceRepository,
            CustomerSessionRepository sessionRepository,
            RefreshTokenRepository refreshTokenRepository
    ) {
        this.deviceRepository = deviceRepository;
        this.sessionRepository = sessionRepository;
        this.refreshTokenRepository = refreshTokenRepository;
    }

    @Transactional
    public void revokeDevice(
            String deviceRef,
            Long authenticatedIdentityId
    ) {

        var device = deviceRepository
                .findByDeviceRefForUpdate(deviceRef)
                .orElseThrow(() ->
                        new IllegalArgumentException("Device not found."));

        if (!device.getCustomerIdentity().getId()
                .equals(authenticatedIdentityId)) {
            throw new IllegalArgumentException("Access denied.");
        }

        if (device.getStatus() == CustomerDeviceStatus.REVOKED) {
            return;
        }

        device.revoke();

        var sessions = sessionRepository.findByDevice_IdAndStatus(
                device.getId(),
                CustomerSessionStatus.ACTIVE
        );

        for (var session : sessions) {
            session.revoke();

            refreshTokenRepository
                    .findBySessionIdForUpdate(session.getId())
                    .forEach(token -> {
                        if (token.getRevokedAt() == null) {
                            token.revoke();
                        }
                    });
        }
    }
}