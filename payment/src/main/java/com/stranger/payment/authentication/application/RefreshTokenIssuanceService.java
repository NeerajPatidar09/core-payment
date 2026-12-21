package com.stranger.payment.authentication.application;

import com.stranger.payment.authentication.api.response.RefreshTokenProperties;
import com.stranger.payment.authentication.infrastructure.persistence.CustomerSessionEntity;
import com.stranger.payment.authentication.infrastructure.persistence.RefreshTokenEntity;
import com.stranger.payment.authentication.infrastructure.persistence.enums.CustomerSessionStatus;
import com.stranger.payment.authentication.infrastructure.persistence.repository.RefreshTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.UUID;

@Service
public class RefreshTokenIssuanceService {

    private final RefreshTokenRepository repository;
    private final RefreshTokenGenerator generator;
    private final RefreshTokenHashService hashService;
    private final RefreshTokenProperties properties;

    public RefreshTokenIssuanceService(
            RefreshTokenRepository repository,
            RefreshTokenGenerator generator,
            RefreshTokenHashService hashService,
            RefreshTokenProperties properties
    ) {
        this.repository = repository;
        this.generator = generator;
        this.hashService = hashService;
        this.properties = properties;
    }

    @Transactional
    public String issue(CustomerSessionEntity session) {

        if (session.getStatus()
                != CustomerSessionStatus.ACTIVE
                || !session.getExpiresAt().isAfter(Instant.now())) {
            throw new IllegalStateException("Session is not active.");
        }

        String rawToken = generator.generate();

        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(properties.expirySeconds());

        if (expiry.isAfter(session.getExpiresAt())) {
            expiry = session.getExpiresAt();
        }

        RefreshTokenEntity entity = RefreshTokenEntity.create(
                UUID.randomUUID().toString(),
                session,
                hashService.hash(rawToken),
                UUID.randomUUID().toString(),
                expiry
        );

        repository.save(entity);

        return rawToken;
    }
}