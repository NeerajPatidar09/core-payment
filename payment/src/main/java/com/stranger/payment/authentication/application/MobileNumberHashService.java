package com.stranger.payment.authentication.application;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class MobileNumberHashService {

    private static final String ALGORITHM = "HmacSHA256";

    private final String hashSecret;

    public MobileNumberHashService(
            @Value("${stranger-pay.authentication.mobile-hash-secret}")
            String hashSecret) {

        if (hashSecret == null
                || hashSecret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException(
                    "Mobile hash secret must contain at least 32 bytes.");
        }

        this.hashSecret = hashSecret;
    }

    public String hash(String mobileNumber) {

        if (mobileNumber == null
                || !mobileNumber.matches("^[6-9][0-9]{9}$")) {
            throw new IllegalArgumentException(
                    "Invalid mobile number.");
        }

        try {
            Mac mac = Mac.getInstance(ALGORITHM);

            SecretKeySpec key = new SecretKeySpec(
                    hashSecret.getBytes(StandardCharsets.UTF_8),
                    ALGORITHM);

            mac.init(key);

            byte[] hash = mac.doFinal(
                    mobileNumber.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(hash);

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to hash mobile number.",
                    exception);
        }
    }
}
