package com.stranger.payment.authentication.application;

import java.security.SecureRandom;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

@Service
public class OtpGeneratorService {

    private static final int OTP_LENGTH = 6;
    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private final SecureRandom secureRandom = new SecureRandom();

    private final String hashSecret;

    public OtpGeneratorService(
            @Value("${stranger-pay.authentication.otp.hash-secret}")
            String hashSecret) {

        if (hashSecret == null || hashSecret.length() < 32) {
            throw new IllegalArgumentException(
                    "OTP hash secret must contain at least 32 characters."
            );
        }

        this.hashSecret = hashSecret;
    }

    /**
     * Generates a cryptographically secure six-digit OTP.
     */
    public String generateOtp() {

        int otp = secureRandom.nextInt(1_000_000);

        return String.format("%06d", otp);
    }

    /**
     * Generates an HMAC-SHA256 hash of the OTP.
     */
    public String hashOtp(
            String challengeRef,
            String otp) {

        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);

            SecretKeySpec key = new SecretKeySpec(
                    hashSecret.getBytes(StandardCharsets.UTF_8),
                    HMAC_ALGORITHM
            );

            mac.init(key);

            String payload = challengeRef + ":" + otp;

            byte[] hash = mac.doFinal(
                    payload.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Unable to securely hash OTP.",
                    exception
            );
        }
    }

    /**
     * Verifies an OTP using constant-time comparison.
     */
    public boolean verifyOtp(
            String challengeRef,
            String rawOtp,
            String storedHash) {

        if (rawOtp == null || storedHash == null) {
            return false;
        }

        String calculatedHash = hashOtp(
                challengeRef,
                rawOtp
        );

        return java.security.MessageDigest.isEqual(
                calculatedHash.getBytes(StandardCharsets.US_ASCII),
                storedHash.getBytes(StandardCharsets.US_ASCII)
        );
    }
}

