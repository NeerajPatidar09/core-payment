package com.stranger.payment.authentication.application;


import com.stranger.payment.authentication.config.OtpProperties;
import com.stranger.payment.authentication.infrastructure.persistence.OtpChallengeEntity;
import com.stranger.payment.authentication.infrastructure.persistence.enums.OtpChallengeStatus;
import com.stranger.payment.authentication.infrastructure.persistence.repository
        .OtpChallengeRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class OtpVerificationService {

    private final OtpChallengeRepository repository;
    private final OtpHashService hashService;
    private final OtpProperties properties;

    public OtpVerificationService(
            OtpChallengeRepository repository,
            OtpHashService hashService,
            OtpProperties properties
    ) {
        this.repository = repository;
        this.hashService = hashService;
        this.properties = properties;
    }

    @Transactional
    public void verify(String challengeRef, String otp) {

        OtpChallengeEntity challenge = repository
                .findByChallengeRefForUpdate(challengeRef)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Invalid OTP challenge."
                        ));

        if (challenge.getStatus()
                != OtpChallengeStatus.PENDING) {
            throw new IllegalStateException(
                    "OTP challenge is no longer active."
            );
        }

        if (!challenge.getExpiresAt().isAfter(Instant.now())) {
            challenge.markExpired();
            return;
        }

        if (challenge.getAttemptCount()
                >= properties.maxAttempts()) {
            challenge.markLocked();
            return;
        }

        boolean valid = hashService.matches(
                challengeRef,
                otp,
                challenge.getOtpHash()
        );

        if (!valid) {
            challenge.recordFailedAttempt(
                    properties.maxAttempts()
            );

            return;
        }

        challenge.markVerified();
    }
}