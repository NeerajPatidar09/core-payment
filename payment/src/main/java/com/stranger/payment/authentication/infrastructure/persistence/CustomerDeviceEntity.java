package com.stranger.payment.authentication.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;

import com.stranger.payment.authentication.infrastructure.persistence.enums.CustomerDeviceStatus;

@Entity
@Table(
    name = "customer_devices",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_customer_device_fingerprint",
        columnNames = {"customer_identity_id", "device_fingerprint"}
    )
)
public class CustomerDeviceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "device_ref", nullable = false,
            unique = true, length = 64)
    private String deviceRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_identity_id", nullable = false)
    private CustomerIdentityEntity customerIdentity;

    @Column(name = "device_fingerprint", nullable = false,
            length = 128)
    private String deviceFingerprint;

    @Column(name = "device_name", length = 100)
    private String deviceName;

    @Column(name = "platform", nullable = false, length = 30)
    private String platform;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CustomerDeviceStatus status;

    @Column(name = "registered_at", nullable = false)
    private Instant registeredAt;

    @Column(name = "last_seen_at")
    private Instant lastSeenAt;

    @Version
    private Long version;

    protected CustomerDeviceEntity() {}

    public static CustomerDeviceEntity create(
            String deviceRef,
            CustomerIdentityEntity identity,
            String fingerprint,
            String deviceName,
            String platform
    ) {
        CustomerDeviceEntity entity = new CustomerDeviceEntity();

        entity.deviceRef = deviceRef;
        entity.customerIdentity = identity;
        entity.deviceFingerprint = fingerprint;
        entity.deviceName = deviceName;
        entity.platform = platform;
        entity.status = CustomerDeviceStatus.ACTIVE;
        entity.registeredAt = Instant.now();

        return entity;
    }

    public void revoke() {
        this.status = CustomerDeviceStatus.REVOKED;
    }

    public void block() {
        this.status = CustomerDeviceStatus.BLOCKED;
    }

    public void updateLastSeen() {
        this.lastSeenAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getDeviceRef() {
        return deviceRef;
    }

    public CustomerIdentityEntity getCustomerIdentity() {
        return customerIdentity;
    }

    public CustomerDeviceStatus getStatus() {
        return status;
    }
}