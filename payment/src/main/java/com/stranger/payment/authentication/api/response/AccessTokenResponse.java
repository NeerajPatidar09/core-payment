package com.stranger.payment.authentication.api.response;

public record AccessTokenResponse(
        String accessToken,
        String tokenType,
        long expiresIn
) {}