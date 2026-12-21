
package com.stranger.payment.security.fts.request;

import com.stranger.payment.authentication.infrastructure.persistence.enums.OtpPurpose;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CustomerOtpDeliveryRequest(

        @NotBlank
        @Size(max = 64)
        String deliveryRef,

        @NotBlank
        @Size(max = 64)
        String challengeRef,

        @NotBlank
        @Size(max = 64)
        String customerRef,

        @NotBlank
        @Pattern(regexp = "^[0-9]{6}$")
        String otp,

        @NotNull
        OtpPurpose purpose

) {}
