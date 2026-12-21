package com.stranger.payment.authentication.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;

import com.stranger.payment.authentication.infrastructure.persistence.enums.CustomerSessionStatus;

@Entity
@Table(
    name = "customer_sessions",
    indexes = {
        @Index(name = "idx_session_customer_status",
               columnList = "customer_identity_id,status"),
        @Index(name = "idx_session_expiry",
               columnList = "expires_at")
    }
)
public class CustomerSessionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "session_ref", nullable = false,
            unique = true, length = 64)
    private String sessionRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_identity_id", nullable = false)
    private CustomerIdentityEntity customerIdentity;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "device_id", nullable = false)
    private CustomerDeviceEntity device;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CustomerSessionStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "last_activity_at")
    private Instant lastActivityAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Version
    private Long version;

    protected CustomerSessionEntity() {}

    public static CustomerSessionEntity create(
            String sessionRef,
            CustomerIdentityEntity identity,
            CustomerDeviceEntity device,
            Instant expiresAt
    ) {
        CustomerSessionEntity entity =
                new CustomerSessionEntity();

        entity.sessionRef = sessionRef;
        entity.customerIdentity = identity;
        entity.device = device;
        entity.status = CustomerSessionStatus.ACTIVE;
        entity.createdAt = Instant.now();
        entity.expiresAt = expiresAt;

        return entity;
    }

    public void revoke() {
        if (status == CustomerSessionStatus.ACTIVE) {
            status = CustomerSessionStatus.REVOKED;
            revokedAt = Instant.now();
        }
    }

    public void expire() {
        if (status == CustomerSessionStatus.ACTIVE) {
            status = CustomerSessionStatus.EXPIRED;
        }
    }


    public void updateActivity() {
        if (status != CustomerSessionStatus.ACTIVE
                || !expiresAt.isAfter(Instant.now())) {
            throw new IllegalStateException(
                    "Session is not active."
            );
        }

        lastActivityAt = Instant.now();
    }

    public String getSessionRef() {
        return sessionRef;
    }

    public CustomerSessionStatus getStatus() {
        return status;
    }

    public CustomerIdentityEntity getCustomerIdentity() {
        return customerIdentity;
    }

    public CustomerDeviceEntity getDevice() {
        return device;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

}