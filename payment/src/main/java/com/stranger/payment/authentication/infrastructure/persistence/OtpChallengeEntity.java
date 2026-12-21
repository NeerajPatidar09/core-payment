package com.stranger.payment.authentication.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;

import com.stranger.payment.authentication.infrastructure.persistence.enums.OtpChallengeStatus;
import com.stranger.payment.authentication.infrastructure.persistence.enums.OtpPurpose;

@Entity
@Table(name = "otp_challenges", indexes = {
        @Index(name = "idx_otp_mobile_created", columnList = "mobile_hash,created_at"),
        @Index(name = "idx_otp_status_expiry", columnList = "status,expires_at")
})
public class OtpChallengeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "challenge_ref", nullable = false, unique = true, length = 64)
    private String challengeRef;

    @Column(name = "fts_customer_ref", nullable = false, length = 64)
    private String ftsCustomerRef;

    @Column(name = "mobile_hash", nullable = false, length = 128)
    private String mobileHash;

    @Column(name = "otp_hash", nullable = false, length = 255)
    private String otpHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OtpPurpose purpose;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OtpChallengeStatus status;

    @Column(name = "attempt_count", nullable = false)
    private int attemptCount;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "verified_at")
    private Instant verifiedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "resend_count", nullable = false)
    private int resendCount;

    @Column(name = "last_sent_at")
    private Instant lastSentAt;

    @Version
    private Long version;

    // @Column(name = "delivery_ref", nullable = false, unique = true, length = 64)
    // private String deliveryRef;

    protected OtpChallengeEntity() {
    }

    public static OtpChallengeEntity create(
            String challengeRef,
            // String deliveryRef,
            String ftsCustomerRef,
            String mobileHash,
            String otpHash,
            OtpPurpose purpose,
            Instant expiresAt) {

        OtpChallengeEntity entity = new OtpChallengeEntity();

        entity.challengeRef = challengeRef;
        // entity.deliveryRef = deliveryRef;
        entity.ftsCustomerRef = ftsCustomerRef;
        entity.mobileHash = mobileHash;
        entity.otpHash = otpHash;
        entity.purpose = purpose;
        entity.status = OtpChallengeStatus.DELIVERY_PENDING;
        entity.attemptCount = 0;
        entity.expiresAt = expiresAt;
        entity.createdAt = Instant.now();
        entity.resendCount = 0;
        entity.lastSentAt = null;

        return entity;
    }

    public void markDeliverySuccessful() {

    if (status != OtpChallengeStatus.DELIVERY_PENDING) {
        throw new IllegalStateException(
                "Challenge is not awaiting delivery.");
    }

    Instant now = Instant.now();

    if (!expiresAt.isAfter(now)) {
        throw new IllegalStateException(
                "OTP challenge has expired.");
    }

    this.status = OtpChallengeStatus.PENDING;
    this.lastSentAt = now;
}

    public void markDeliveryFailed() {

        if (status == OtpChallengeStatus.DELIVERY_PENDING) {
            this.status = OtpChallengeStatus.DELIVERY_FAILED;
        }
    }

    public void markInitialDeliverySuccessful() {

        if (status != OtpChallengeStatus.PENDING) {
            throw new IllegalStateException(
                    "OTP challenge is not active.");
        }

        if (lastSentAt != null) {
            throw new IllegalStateException(
                    "Initial OTP delivery already recorded.");
        }

        Instant now = Instant.now();

        if (!expiresAt.isAfter(now)) {
            throw new IllegalStateException(
                    "OTP challenge has expired.");
        }

        this.lastSentAt = now;
    }

    public void incrementAttempt() {
        this.attemptCount++;
    }

    public void markVerified() {
        if (status != OtpChallengeStatus.PENDING
                || !expiresAt.isAfter(Instant.now())) {
            throw new IllegalStateException(
                    "OTP challenge is not valid.");
        }

        this.status = OtpChallengeStatus.VERIFIED;
        this.verifiedAt = Instant.now();
    }

    public void recordFailedAttempt(int maxAttempts) {

        if (status != OtpChallengeStatus.PENDING
                || !expiresAt.isAfter(Instant.now())) {
            throw new IllegalStateException(
                    "OTP challenge is no longer active.");
        }

        attemptCount++;

        if (attemptCount >= maxAttempts) {
            status = OtpChallengeStatus.LOCKED;
        }
    }

    // public String getDeliveryRef() {
    //     return deliveryRef;
    // }

    public void markExpired() {
        if (status == OtpChallengeStatus.PENDING) {
            this.status = OtpChallengeStatus.EXPIRED;
        }
    }

    public void markLocked() {
        if (status == OtpChallengeStatus.PENDING) {
            this.status = OtpChallengeStatus.LOCKED;
        }
    }

    public String getOtpHash() {
        return otpHash;
    }

    public String getChallengeRef() {
        return challengeRef;
    }

    public OtpChallengeStatus getStatus() {
        return status;
    }

    public int getAttemptCount() {
        return attemptCount;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public String getFtsCustomerRef() {
        return ftsCustomerRef;
    }

    public int getResendCount() {
        return resendCount;
    }

    public Instant getLastSentAt() {
        return lastSentAt;
    }

    public OtpPurpose getPurpose() {
        return purpose;
    }

    public String getMobileHash() {
    return mobileHash;
}

    public void recordSuccessfulResend(
        String newOtpHash,
        Instant newExpiresAt,
        int maxResends,
        long cooldownSeconds,
        Instant sentAt) {

        if (newOtpHash == null || newOtpHash.isBlank()) {
            throw new IllegalArgumentException(
                    "OTP hash cannot be empty.");
        }

        if (newExpiresAt == null || sentAt == null) {
            throw new IllegalArgumentException(
                    "Delivery timestamps are required.");
        }

        if (status != OtpChallengeStatus.PENDING) {
            throw new IllegalStateException(
                    "OTP challenge is not active.");
        }

        if (!expiresAt.isAfter(sentAt)) {
            throw new IllegalStateException(
                    "OTP challenge has expired.");
        }

        if (lastSentAt == null) {
            throw new IllegalStateException(
                    "Initial OTP delivery has not been recorded.");
        }

        if (resendCount >= maxResends) {
            throw new IllegalStateException(
                    "Maximum OTP resend limit reached.");
        }

        if (lastSentAt.plusSeconds(cooldownSeconds).isAfter(sentAt)) {
            throw new IllegalStateException(
                    "OTP resend cooldown is active.");
        }

        if (!newExpiresAt.isAfter(sentAt)) {
            throw new IllegalArgumentException(
                    "New OTP expiry must be in the future.");
        }

        this.otpHash = newOtpHash;
        this.expiresAt = newExpiresAt;
        this.lastSentAt = sentAt;
        this.resendCount++;
        this.attemptCount = 0;
    }


public void validateResendAllowed(
        int maxResends,
        long cooldownSeconds,
        Instant now) {

    if (status != OtpChallengeStatus.PENDING) {
        throw new IllegalStateException(
                "OTP challenge is not active.");
    }

    if (!expiresAt.isAfter(now)) {
        throw new IllegalStateException(
                "OTP challenge has expired.");
    }

    if (lastSentAt == null) {
        throw new IllegalStateException(
                "Initial OTP delivery has not been recorded.");
    }

    if (resendCount >= maxResends) {
        throw new IllegalStateException(
                "Maximum OTP resend limit reached.");
    }

    if (lastSentAt.plusSeconds(cooldownSeconds).isAfter(now)) {
        throw new IllegalStateException(
                "OTP resend cooldown is active.");
    }
}


}