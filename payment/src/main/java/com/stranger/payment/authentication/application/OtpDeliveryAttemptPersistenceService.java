package com.stranger.payment.authentication.application;

import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.stranger.payment.authentication.infrastructure.persistence.OtpChallengeEntity;
import com.stranger.payment.authentication.infrastructure.persistence.OtpDeliveryAttemptEntity;
import com.stranger.payment.authentication.infrastructure.persistence.enums.OtpChallengeStatus;
import com.stranger.payment.authentication.infrastructure.persistence.enums.OtpDeliveryAttemptStatus;
import com.stranger.payment.authentication.infrastructure.persistence.repository.OtpChallengeRepository;
import com.stranger.payment.authentication.infrastructure.persistence.repository.OtpDeliveryAttemptRepository;

@Service
public class OtpDeliveryAttemptPersistenceService {

    private final OtpDeliveryAttemptRepository attemptRepository;
    private final OtpChallengeRepository challengeRepository;

    public OtpDeliveryAttemptPersistenceService(
            OtpDeliveryAttemptRepository attemptRepository,
            OtpChallengeRepository challengeRepository) {

        this.attemptRepository = attemptRepository;
        this.challengeRepository = challengeRepository;
    }

    @Transactional
    public void createAttempt(
            String deliveryRef,
            String challengeRef,
            String otpHash) {

        OtpDeliveryAttemptEntity attempt =
                OtpDeliveryAttemptEntity.create(
                        deliveryRef,
                        challengeRef,
                        otpHash);

        attemptRepository.saveAndFlush(attempt);
    }

    /**
     * Confirms the initial OTP delivery.
     * Both database updates commit together.
     */
    @Transactional
    public void markInitialAccepted(String deliveryRef) {

        OtpDeliveryAttemptEntity attempt = getAttemptForUpdate(deliveryRef);

        if (attempt.getStatus() != OtpDeliveryAttemptStatus.PENDING) {
            throw new IllegalStateException(
                    "Delivery attempt is not pending.");
        }

        OtpChallengeEntity challenge = getChallengeForUpdate(
                attempt.getChallengeRef());

        if (challenge.getStatus()
                != OtpChallengeStatus.DELIVERY_PENDING) {
            throw new IllegalStateException(
                    "Challenge is not awaiting initial delivery.");
        }

        challenge.markDeliverySuccessful();
        attempt.markAccepted();
    }

    /**
     * Confirms a resend and replaces the active OTP hash.
     */
    @Transactional
    public void markResendAccepted(
            String deliveryRef,
            String newOtpHash,
            Instant newExpiresAt,
            int maxResends,
            long cooldownSeconds) {

        OtpDeliveryAttemptEntity attempt = getAttemptForUpdate(deliveryRef);

        if (attempt.getStatus() != OtpDeliveryAttemptStatus.PENDING) {
            throw new IllegalStateException(
                    "Delivery attempt is not pending.");
        }

        OtpChallengeEntity challenge = getChallengeForUpdate(
                attempt.getChallengeRef());

        challenge.recordSuccessfulResend(
                newOtpHash,
                newExpiresAt,
                maxResends,
                cooldownSeconds,
                Instant.now());

        attempt.markAccepted();
    }

    /**
     * Records an explicit rejection.
     */
    @Transactional
    public void markRejected(String deliveryRef) {

        OtpDeliveryAttemptEntity attempt = getAttemptForUpdate(deliveryRef);

        if (attempt.getStatus() != OtpDeliveryAttemptStatus.PENDING) {
            return;
        }

        OtpChallengeEntity challenge = getChallengeForUpdate(
                attempt.getChallengeRef());

        if (challenge.getStatus()
                == OtpChallengeStatus.DELIVERY_PENDING) {
            challenge.markDeliveryFailed();
        }

        attempt.markRejected();
    }

    /**
     * Records an uncertain delivery outcome.
     */
    @Transactional
    public void markUnknown(String deliveryRef) {

        OtpDeliveryAttemptEntity attempt = getAttemptForUpdate(deliveryRef);

        if (attempt.getStatus() == OtpDeliveryAttemptStatus.PENDING) {
            attempt.markUnknown();
        }
    }

    private OtpDeliveryAttemptEntity getAttemptForUpdate(
            String deliveryRef) {

        return attemptRepository.findByDeliveryRefForUpdate(deliveryRef)
                .orElseThrow(() -> new IllegalStateException(
                        "OTP delivery attempt not found."));
    }

    private OtpChallengeEntity getChallengeForUpdate(
            String challengeRef) {

        return challengeRepository.findByChallengeRefForUpdate(challengeRef)
                .orElseThrow(() -> new IllegalStateException(
                        "OTP challenge not found."));
    }

    @Transactional
public void prepareResend(
        String deliveryRef,
        String challengeRef,
        String newOtpHash,
        int maxResends,
        long cooldownSeconds) {

    OtpChallengeEntity challenge = challengeRepository
            .findByChallengeRefForUpdate(challengeRef)
            .orElseThrow(() -> new IllegalStateException(
                    "OTP challenge not found."));

    challenge.validateResendAllowed(
            maxResends,
            cooldownSeconds,
            Instant.now());

    boolean unresolvedAttempt =
            attemptRepository.existsByChallengeRefAndStatusIn(
                    challengeRef,
                    java.util.List.of(
                            OtpDeliveryAttemptStatus.PENDING,
                            OtpDeliveryAttemptStatus.UNKNOWN));

    if (unresolvedAttempt) {
        throw new IllegalStateException(
                "An earlier OTP delivery is awaiting reconciliation.");
    }

    OtpDeliveryAttemptEntity attempt =
            OtpDeliveryAttemptEntity.create(
                    deliveryRef,
                    challengeRef,
                    newOtpHash);

    attemptRepository.saveAndFlush(attempt);
}
}
