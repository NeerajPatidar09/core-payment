package com.stranger.payment.authentication.application;


import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class OtpGenerator {

    private final SecureRandom secureRandom = new SecureRandom();

    public String generate(int length) {

        if (length != 6) {
            throw new IllegalArgumentException(
                    "OTP length must be six digits."
            );
        }

        int value = secureRandom.nextInt(1_000_000);

        return String.format("%06d", value);
    }
}