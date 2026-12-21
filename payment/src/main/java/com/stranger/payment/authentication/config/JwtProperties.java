package com.stranger.payment.authentication.config;


import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "stranger-pay.security.jwt")
public record JwtProperties(
        String issuer,
        String audience,
        long accessTokenExpirySeconds,
        String privateKeyLocation,
        String publicKeyLocation
) {
    public JwtProperties {
        if (issuer == null || issuer.isBlank()
                || audience == null || audience.isBlank()
                || accessTokenExpirySeconds <= 0
                || privateKeyLocation == null
                || publicKeyLocation == null) {
            throw new IllegalArgumentException(
                    "Invalid JWT configuration."
            );
        }
    }
}