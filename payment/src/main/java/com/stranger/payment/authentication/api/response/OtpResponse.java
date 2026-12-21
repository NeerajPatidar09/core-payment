package com.stranger.payment.authentication.api.response;

public record OtpResponse(
        boolean success,
        String message,
        String challengeRef,
        long expiresInSeconds

) {}
