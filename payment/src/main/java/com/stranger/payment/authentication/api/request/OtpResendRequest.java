package com.stranger.payment.authentication.api.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OtpResendRequest(

        @NotBlank
        @Size(max = 64)
        String challengeRef

) {}
