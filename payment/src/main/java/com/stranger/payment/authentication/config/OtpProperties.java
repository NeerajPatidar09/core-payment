package com.stranger.payment.authentication.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "stranger-pay.authentication.otp")
public record OtpProperties(
        int length,
        long expirySeconds,
        int maxAttempts,
        long resendCooldownSeconds,
        int maxResends,
        String hashSecret
) {
    public OtpProperties {
        if (length != 6
                || expirySeconds <= 0
                || maxAttempts < 1
                || resendCooldownSeconds <= 0
                || maxResends < 0
                || hashSecret == null
                || hashSecret.isBlank()) {
            throw new IllegalArgumentException(
                    "Invalid OTP configuration."
            );
        }
    }
}