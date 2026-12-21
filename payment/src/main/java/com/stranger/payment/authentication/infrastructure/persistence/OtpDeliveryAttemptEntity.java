package com.stranger.payment.authentication.infrastructure.persistence;

import java.time.Instant;
import jakarta.persistence.*;
import com.stranger.payment.authentication.infrastructure.persistence.enums.OtpDeliveryAttemptStatus;

@Entity
@Table(name = "otp_delivery_attempts", uniqueConstraints = {
        @UniqueConstraint(name = "uk_otp_delivery_attempt_ref", columnNames = "delivery_ref")
}, indexes = {
        @Index(name = "idx_otp_delivery_challenge", columnList = "challenge_ref,created_at")
})
public class OtpDeliveryAttemptEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "delivery_ref", nullable = false, length = 64)
    private String deliveryRef;

    @Column(name = "challenge_ref", nullable = false, length = 64)
    private String challengeRef;

    @Column(name = "otp_hash", nullable = false, length = 255)
    private String otpHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OtpDeliveryAttemptStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    private Long version;

    protected OtpDeliveryAttemptEntity() {
    }

    public static OtpDeliveryAttemptEntity create(
            String deliveryRef,
            String challengeRef,
            String otpHash) {

        OtpDeliveryAttemptEntity entity = new OtpDeliveryAttemptEntity();

        entity.deliveryRef = deliveryRef;
        entity.challengeRef = challengeRef;
        entity.otpHash = otpHash;
        entity.status = OtpDeliveryAttemptStatus.PENDING;
        entity.createdAt = Instant.now();
        entity.updatedAt = Instant.now();

        return entity;
    }

    public void markAccepted() {
        if (status != OtpDeliveryAttemptStatus.PENDING) {
            throw new IllegalStateException(
                    "Delivery attempt is not pending.");
        }

        status = OtpDeliveryAttemptStatus.ACCEPTED;
        updatedAt = Instant.now();
    }

    public void markRejected() {
        if (status != OtpDeliveryAttemptStatus.PENDING) {
            throw new IllegalStateException(
                    "Delivery attempt is not pending.");
        }

        status = OtpDeliveryAttemptStatus.REJECTED;
        updatedAt = Instant.now();
    }

    public void markUnknown() {
        if (status == OtpDeliveryAttemptStatus.PENDING) {
            status = OtpDeliveryAttemptStatus.UNKNOWN;
            updatedAt = Instant.now();
        }
    }

    public String getDeliveryRef() {
        return deliveryRef;
    }

    public String getChallengeRef() {
        return challengeRef;
    }

    public String getOtpHash() {
        return otpHash;
    }

    public OtpDeliveryAttemptStatus getStatus() {
        return status;
    }

    public boolean isPending() {
        return status == OtpDeliveryAttemptStatus.PENDING;
    }
}
