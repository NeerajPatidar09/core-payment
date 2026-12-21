package com.stranger.payment.authentication.api.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record OtpRequest(

        @NotBlank
        @Pattern(regexp = "^[6-9][0-9]{9}$")
        String mobileNumber

) {}