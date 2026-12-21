package com.stranger.payment.authentication.application;

import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.stranger.payment.authentication.api.response.OtpChallengeSnapshot;
import com.stranger.payment.authentication.infrastructure.persistence.OtpChallengeEntity;
import com.stranger.payment.authentication.infrastructure.persistence.enums.OtpPurpose;
import com.stranger.payment.authentication.infrastructure.persistence.repository.OtpChallengeRepository;

@Service
public class OtpChallengePersistenceService {

    private final OtpChallengeRepository challengeRepository;

    public OtpChallengePersistenceService(OtpChallengeRepository challengeRepository) {
        this.challengeRepository = challengeRepository;
    }

    public String createChallenge(String challengeRef,String customerRef,String mobileHash,String otpHash,OtpPurpose purpose,Instant expiresAt) {
        OtpChallengeEntity challenge = OtpChallengeEntity.create(challengeRef,customerRef,mobileHash,otpHash,purpose,expiresAt);
        challengeRepository.saveAndFlush(challenge);
        return challenge.getChallengeRef();
    }

    @Transactional
    public void markDeliverySuccessful(String challengeRef) {
        OtpChallengeEntity challenge = challengeRepository.findByChallengeRefForUpdate(challengeRef).orElseThrow(() -> new IllegalStateException("OTP challenge not found."));
        challenge.markDeliverySuccessful();
    }

    // @Transactional(readOnly = true)
    // public OtpChallengeSnapshot getSnapshot(String challengeRef) {
    //     OtpChallengeEntity challenge = challengeRepository.findByChallengeRefForUpdate(challengeRef).orElseThrow(() -> new IllegalArgumentException("OTP challenge not found."));
    //     return new OtpChallengeSnapshot(challenge.getChallengeRef(),challenge.getFtsCustomerRef(),challenge.getPurpose(),challenge.getMobileHash());
    // }

    @Transactional(readOnly = true)
    public OtpChallengeSnapshot getSnapshot(String challengeRef) {
    OtpChallengeEntity challenge = challengeRepository.findByChallengeRef(challengeRef).orElseThrow(() -> new IllegalArgumentException("OTP challenge not found."));
    return new OtpChallengeSnapshot(challenge.getChallengeRef(),challenge.getFtsCustomerRef(),challenge.getPurpose(),challenge.getMobileHash());
    }

    @Transactional
    public void markDeliveryFailed(String challengeRef) {
        OtpChallengeEntity challenge = challengeRepository.findByChallengeRefForUpdate(challengeRef).orElseThrow(() -> new IllegalStateException("OTP challenge not found."));
        challenge.markDeliveryFailed();
    }
}
