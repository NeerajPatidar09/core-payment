package com.stranger.payment.authentication.api.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record OtpVerificationRequest(

        @NotBlank
        String challengeRef,

        @NotBlank
        @Pattern(regexp = "^[0-9]{6}$")
        String otp

) {}
