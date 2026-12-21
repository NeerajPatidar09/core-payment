package com.stranger.payment.authentication.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;

import com.stranger.payment.authentication.infrastructure.persistence.enums.CustomerIdentityStatus;

@Entity
@Table(
    name = "customer_identities",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_customer_identity_fts_ref",
            columnNames = "fts_customer_ref"
        )
    }
)
public class CustomerIdentityEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "identity_ref", nullable = false,
            unique = true, length = 64)
    private String identityRef;

    @Column(name = "fts_customer_ref", nullable = false,
            length = 64)
    private String ftsCustomerRef;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CustomerIdentityStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    private Long version;

    protected CustomerIdentityEntity() {}

    public static CustomerIdentityEntity create(
            String identityRef,
            String ftsCustomerRef
    ) {
        CustomerIdentityEntity entity =
                new CustomerIdentityEntity();

        entity.identityRef = identityRef;
        entity.ftsCustomerRef = ftsCustomerRef;
        entity.status = CustomerIdentityStatus.ACTIVE;
        entity.createdAt = Instant.now();
        entity.updatedAt = Instant.now();

        return entity;
    }

    public void updateStatus(CustomerIdentityStatus status) {
        this.status = status;
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getIdentityRef() {
        return identityRef;
    }

    public String getFtsCustomerRef() {
        return ftsCustomerRef;
    }

    public CustomerIdentityStatus getStatus() {
        return status;
    }
}