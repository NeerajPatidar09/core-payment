package com.stranger.payment.authentication.application;

import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.stranger.payment.authentication.api.response.OtpVerificationResponse;
import com.stranger.payment.authentication.application.OtpGeneratorService;
import com.stranger.payment.authentication.config.OtpProperties;
import com.stranger.payment.authentication.infrastructure.persistence.CustomerIdentityEntity;
import com.stranger.payment.authentication.infrastructure.persistence.OtpChallengeEntity;
import com.stranger.payment.authentication.infrastructure.persistence.enums.CustomerIdentityStatus;
import com.stranger.payment.authentication.infrastructure.persistence.enums.OtpChallengeStatus;
import com.stranger.payment.authentication.infrastructure.persistence.repository.CustomerIdentityRepository;
import com.stranger.payment.authentication.infrastructure.persistence.repository.OtpChallengeRepository;

@Service
public class OtpVerificationPersistenceService {

    private final OtpChallengeRepository challengeRepository;
    private final CustomerIdentityRepository identityRepository;
    private final OtpGeneratorService otpGeneratorService;
    private final OtpProperties otpProperties;

    public OtpVerificationPersistenceService(
            OtpChallengeRepository challengeRepository,
            CustomerIdentityRepository identityRepository,
            OtpGeneratorService otpGeneratorService,
            OtpProperties otpProperties) {

        this.challengeRepository = challengeRepository;
        this.identityRepository = identityRepository;
        this.otpGeneratorService = otpGeneratorService;
        this.otpProperties = otpProperties;
    }

    @Transactional
    public OtpVerificationResponse verify(
            String challengeRef,
            String rawOtp) {

        OtpChallengeEntity challenge = challengeRepository
                .findByChallengeRefForUpdate(challengeRef)
                .orElse(null);

        if (challenge == null) {
            return failure(challengeRef, "Invalid OTP challenge.");
        }

        if (challenge.getStatus() != OtpChallengeStatus.PENDING) {
            return failure(challengeRef, "OTP challenge is not active.");
        }

        if (!challenge.getExpiresAt().isAfter(Instant.now())) {
            challenge.markExpired();
            return failure(challengeRef, "OTP has expired.");
        }

        if (challenge.getAttemptCount() >= otpProperties.maxAttempts()) {
            challenge.markLocked();
            return failure(challengeRef, "Maximum OTP attempts reached.");
        }

        boolean valid = otpGeneratorService.verifyOtp(
                challengeRef,
                rawOtp,
                challenge.getOtpHash());

        if (!valid) {
            challenge.recordFailedAttempt(otpProperties.maxAttempts());

            String message = challenge.getStatus() == OtpChallengeStatus.LOCKED
                    ? "Maximum OTP attempts reached."
                    : "Invalid OTP.";

            return failure(challengeRef, message);
        }

        // Check an existing identity before consuming the OTP.
        CustomerIdentityEntity identity = identityRepository
                .findByFtsCustomerRef(challenge.getFtsCustomerRef())
                .orElse(null);

        if (identity != null
                && identity.getStatus() != CustomerIdentityStatus.ACTIVE) {
            return failure(
                    challengeRef,
                    "Customer identity is not active.");
        }

        // Consume OTP only after successful verification.
        challenge.markVerified();

        if (identity == null) {
            identity = CustomerIdentityEntity.create(
                    UUID.randomUUID().toString(),
                    challenge.getFtsCustomerRef());

            identityRepository.save(identity);
        }

        return new OtpVerificationResponse(
                true,
                "OTP verified successfully.",
                challengeRef,
                true);
    }

    private OtpVerificationResponse failure(
            String challengeRef,
            String message) {

        return new OtpVerificationResponse(
                false,
                message,
                challengeRef,
                false);
    }
}
