package com.stranger.payment.authentication.application;

import org.springframework.stereotype.Component;

import com.stranger.payment.authentication.api.response.RefreshTokenProperties;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

@Component
public class RefreshTokenHashService {

    private final byte[] secret;

    public RefreshTokenHashService(RefreshTokenProperties properties) {
        this.secret = properties.hashSecret()
                .getBytes(StandardCharsets.UTF_8);
    }

    public String hash(String token) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");

            mac.init(new SecretKeySpec(secret, "HmacSHA256"));

            return HexFormat.of().formatHex(
                    mac.doFinal(token.getBytes(StandardCharsets.UTF_8))
            );

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Refresh token hashing failed.", exception
            );
        }
    }
}