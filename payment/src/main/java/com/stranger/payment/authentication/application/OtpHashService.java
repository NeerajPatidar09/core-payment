package com.stranger.payment.authentication.application;

import com.stranger.payment.authentication.config.OtpProperties;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

@Component
public class OtpHashService {

    private final OtpProperties properties;

    public OtpHashService(OtpProperties properties) {
        this.properties = properties;
    }

    public String hash(String challengeRef, String otp) {

        try {
            Mac mac = Mac.getInstance("HmacSHA256");

            mac.init(new SecretKeySpec(
                    properties.hashSecret().getBytes(
                            StandardCharsets.UTF_8
                    ),
                    "HmacSHA256"
            ));

            String input = challengeRef + ":" + otp;

            byte[] result = mac.doFinal(
                    input.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(result);

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to generate OTP hash.", exception
            );
        }
    }

    public boolean matches(
            String challengeRef,
            String otp,
            String storedHash
    ) {
        byte[] expected = HexFormat.of().parseHex(storedHash);
        byte[] actual = HexFormat.of().parseHex(
                hash(challengeRef, otp)
        );

        return java.security.MessageDigest.isEqual(
                expected, actual
        );
    }
}