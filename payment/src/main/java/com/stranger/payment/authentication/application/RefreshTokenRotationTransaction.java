package com.stranger.payment.authentication.application;

import com.stranger.payment.authentication.api.response.RefreshTokenProperties;
import com.stranger.payment.authentication.infrastructure.persistence.RefreshTokenEntity;
import com.stranger.payment.authentication.infrastructure.persistence.enums.CustomerDeviceStatus;
import com.stranger.payment.authentication.infrastructure.persistence.enums.CustomerIdentityStatus;
import com.stranger.payment.authentication.infrastructure.persistence.enums.CustomerSessionStatus;
import com.stranger.payment.authentication.infrastructure.persistence.repository.RefreshTokenRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class RefreshTokenRotationTransaction {

    private final RefreshTokenRepository repository;
    private final RefreshTokenGenerator generator;
    private final RefreshTokenHashService hashService;
    private final RefreshTokenProperties properties;

    public RefreshTokenRotationTransaction(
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
    public RotationResult rotate(String rawToken) {

        String tokenHash = hashService.hash(rawToken);

        RefreshTokenEntity current = repository
                .findByTokenHashForUpdate(tokenHash)
                .orElse(null);

        if (current == null) {
            return RotationResult.invalid();
        }

        // Reuse detection
        if (current.getUsedAt() != null) {
            var family = repository.findFamilyForUpdate(
                    current.getFamilyId()
            );

            family.forEach(RefreshTokenEntity::revoke);
            current.getSession().revoke();

            return RotationResult.reuseDetected();
        }

        if (current.getRevokedAt() != null
                || !current.getExpiresAt().isAfter(Instant.now())) {
            return RotationResult.invalid();
        }

        var session = current.getSession();

        if (session.getStatus()
                != CustomerSessionStatus.ACTIVE
                || !session.getExpiresAt().isAfter(Instant.now())) {
            return RotationResult.invalid();
        }

        if (session.getCustomerIdentity().getStatus()
                != CustomerIdentityStatus.ACTIVE
                || session.getDevice().getStatus()
                != CustomerDeviceStatus.ACTIVE) {
            session.revoke();
            return RotationResult.invalid();
        }

        String newRawToken = generator.generate();
        String newTokenRef = UUID.randomUUID().toString();

        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(properties.expirySeconds());

        if (expiry.isAfter(session.getExpiresAt())) {
            expiry = session.getExpiresAt();
        }

        if (!expiry.isAfter(now)) {
            return RotationResult.invalid();
        }

        RefreshTokenEntity replacement = RefreshTokenEntity.create(
                newTokenRef,
                session,
                hashService.hash(newRawToken),
                current.getFamilyId(),
                expiry
        );

        current.markUsed(newTokenRef);

        repository.save(replacement);

        return RotationResult.rotated(
                newRawToken,
                session
        );
    }

    public record RotationResult(
            RotationStatus status,
            String rawRefreshToken,
            com.stranger.payment.authentication.infrastructure.persistence.CustomerSessionEntity session
    ) {
        static RotationResult invalid() {
            return new RotationResult(
                    RotationStatus.INVALID, null, null
            );
        }

        static RotationResult reuseDetected() {
            return new RotationResult(
                    RotationStatus.REUSE_DETECTED, null, null
            );
        }

        static RotationResult rotated(String token,
                com.stranger.payment.authentication.infrastructure.persistence.CustomerSessionEntity session) {
            return new RotationResult(
                    RotationStatus.ROTATED, token, session
            );
        }
    }

    public enum RotationStatus {
        ROTATED,
        INVALID,
        REUSE_DETECTED
    }
}