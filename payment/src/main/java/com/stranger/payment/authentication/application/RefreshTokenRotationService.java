package com.stranger.payment.authentication.application;

import org.springframework.stereotype.Service;

import com.stranger.payment.authentication.api.exception.InvalidRefreshTokenException;
import com.stranger.payment.authentication.api.response.TokenPairResponse;
@Service
public class RefreshTokenRotationService {

    private final RefreshTokenRotationTransaction rotationTransaction;
    private final JwtTokenService jwtTokenService;

    public RefreshTokenRotationService(
            RefreshTokenRotationTransaction rotationTransaction,
            JwtTokenService jwtTokenService
    ) {
        this.rotationTransaction = rotationTransaction;
        this.jwtTokenService = jwtTokenService;
    }

    public TokenPairResponse refresh(String rawRefreshToken) {

        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new InvalidRefreshTokenException();
        }

        var result = rotationTransaction.rotate(rawRefreshToken);

        if (result.status()
                != RefreshTokenRotationTransaction.RotationStatus.ROTATED) {

            // Reuse detection has already committed family revocation.
            throw new InvalidRefreshTokenException();
        }

        var accessToken = jwtTokenService.generateAccessToken(
                result.session().getCustomerIdentity(),
                result.session()
        );

        return new TokenPairResponse(
                accessToken.accessToken(),
                result.rawRefreshToken(),
                "Bearer",
                accessToken.expiresIn()
        );
    }
}