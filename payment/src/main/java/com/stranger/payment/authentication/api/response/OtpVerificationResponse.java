package com.stranger.payment.authentication.api.response;

public record OtpVerificationResponse(boolean success,String message,String challengeRef,boolean verified) {}
