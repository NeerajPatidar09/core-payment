package com.stranger.payment.authentication.application;

import com.stranger.payment.authentication.infrastructure.persistence.repository.CustomerSessionRepository;
import com.stranger.payment.authentication.infrastructure.persistence.repository.RefreshTokenRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerLogoutService {

    private final CustomerSessionRepository sessionRepository;
    private final RefreshTokenRepository refreshTokenRepository;

    public CustomerLogoutService(
            CustomerSessionRepository sessionRepository,
            RefreshTokenRepository refreshTokenRepository
    ) {
        this.sessionRepository = sessionRepository;
        this.refreshTokenRepository = refreshTokenRepository;
    }

    @Transactional
    public void logout(String sessionRef, Long authenticatedIdentityId) {

        var session = sessionRepository
                .findBySessionRefForUpdate(sessionRef)
                .orElseThrow(() ->
                        new IllegalArgumentException("Session not found."));

        if (!session.getCustomerIdentity().getId()
                .equals(authenticatedIdentityId)) {
            throw new IllegalArgumentException("Access denied.");
        }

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