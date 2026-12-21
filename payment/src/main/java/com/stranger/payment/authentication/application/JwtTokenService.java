package com.stranger.payment.authentication.application;


import com.stranger.payment.authentication.api.response.AccessTokenResponse;
import com.stranger.payment.authentication.config.JwtProperties;
import com.stranger.payment.authentication.infrastructure.persistence.CustomerIdentityEntity;
import com.stranger.payment.authentication.infrastructure.persistence.CustomerSessionEntity;
import com.stranger.payment.authentication.infrastructure.persistence.enums.CustomerIdentityStatus;
import com.stranger.payment.authentication.infrastructure.persistence.enums.CustomerSessionStatus;

import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class JwtTokenService {

    private final JwtEncoder jwtEncoder;
    private final JwtProperties properties;

    public JwtTokenService(
            JwtEncoder jwtEncoder,
            JwtProperties properties
    ) {
        this.jwtEncoder = jwtEncoder;
        this.properties = properties;
    }

    public AccessTokenResponse generateAccessToken(
            CustomerIdentityEntity identity,
            CustomerSessionEntity session
    ) {

        if (identity.getStatus() != CustomerIdentityStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Customer identity is not active."
            );
        }

        if (session.getStatus() != CustomerSessionStatus.ACTIVE
                || !session.getExpiresAt().isAfter(Instant.now())) {
            throw new IllegalStateException(
                    "Customer session is not active."
            );
        }

        if (!session.getCustomerIdentity().getId()
                .equals(identity.getId())) {
            throw new IllegalArgumentException(
                    "Session does not belong to this customer."
            );
        }

        Instant now = Instant.now();

        Instant expiry = now.plusSeconds(
                properties.accessTokenExpirySeconds()
        );

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(properties.issuer())
                .subject(identity.getIdentityRef())
                .audience(List.of(properties.audience()))
                .issuedAt(now)
                .expiresAt(expiry)
                .id(UUID.randomUUID().toString())
                .claim("customer_ref", identity.getFtsCustomerRef())
                .claim("session_ref", session.getSessionRef())
                .build();

        JwsHeader header = JwsHeader
                .with(SignatureAlgorithm.RS256)
                .keyId("stranger-pay-signing-key-1")
                .build();

        Jwt jwt = jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        );

        return new AccessTokenResponse(
                jwt.getTokenValue(),
                "Bearer",
                properties.accessTokenExpirySeconds()
        );
    }
}