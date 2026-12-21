package com.stranger.payment.authentication.application;

import com.stranger.payment.authentication.infrastructure.persistence.enums.CustomerSessionStatus;
import com.stranger.payment.authentication.infrastructure.persistence.repository.CustomerSessionRepository;
import com.stranger.payment.authentication.infrastructure.persistence.repository.RefreshTokenRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerLogoutAllService {

    private final CustomerSessionRepository sessionRepository;
    private final RefreshTokenRepository refreshTokenRepository;

    public CustomerLogoutAllService(
            CustomerSessionRepository sessionRepository,
            RefreshTokenRepository refreshTokenRepository
    ) {
        this.sessionRepository = sessionRepository;
        this.refreshTokenRepository = refreshTokenRepository;
    }

    @Transactional
    public void logoutAll(Long identityId) {

        var sessions = sessionRepository
                .findByCustomerIdentity_IdAndStatus(
                        identityId,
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