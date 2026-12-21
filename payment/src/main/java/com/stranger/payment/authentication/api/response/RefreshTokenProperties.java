package com.stranger.payment.authentication.api.response;


import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "stranger-pay.authentication.refresh")
public record RefreshTokenProperties(
        long expirySeconds,
        String hashSecret
) {
    public RefreshTokenProperties {
        if (expirySeconds <= 0
                || hashSecret == null
                || hashSecret.isBlank()) {
            throw new IllegalArgumentException(
                    "Invalid refresh token configuration."
            );
        }
    }
}