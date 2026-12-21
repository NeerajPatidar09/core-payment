package com.stranger.payment.authentication.infrastructure.persistence;


import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "refresh_tokens",
    indexes = {
        @Index(name = "idx_refresh_family", columnList = "family_id"),
        @Index(name = "idx_refresh_session", columnList = "session_id")
    },
    uniqueConstraints = @UniqueConstraint(
        name = "uk_refresh_token_hash",
        columnNames = "token_hash"
    )
)
public class RefreshTokenEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "token_ref", nullable = false,
            unique = true, length = 64)
    private String tokenRef;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private CustomerSessionEntity session;

    @Column(name = "token_hash", nullable = false,
            length = 128)
    private String tokenHash;

    @Column(name = "family_id", nullable = false, length = 64)
    private String familyId;

    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "replaced_by_token_ref", length = 64)
    private String replacedByTokenRef;

    @Version
    private Long version;

    protected RefreshTokenEntity() {}

    public static RefreshTokenEntity create(
            String tokenRef,
            CustomerSessionEntity session,
            String tokenHash,
            String familyId,
            Instant expiresAt
    ) {
        RefreshTokenEntity entity = new RefreshTokenEntity();

        entity.tokenRef = tokenRef;
        entity.session = session;
        entity.tokenHash = tokenHash;
        entity.familyId = familyId;
        entity.issuedAt = Instant.now();
        entity.expiresAt = expiresAt;

        return entity;
    }

    public void markUsed(String replacementTokenRef) {
        if (usedAt != null || revokedAt != null
                || !expiresAt.isAfter(Instant.now())) {
            throw new IllegalStateException(
                    "Refresh token is not valid."
            );
        }

        usedAt = Instant.now();
        replacedByTokenRef = replacementTokenRef;
    }

    public void revoke() {
        revokedAt = Instant.now();
    }

    public String getTokenRef() {
        return tokenRef;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public String getFamilyId() {
        return familyId;
    }

    public CustomerSessionEntity getSession() {
        return session;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getUsedAt() {
        return usedAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }
}
