package com.stranger.payment.authentication.api.response;

import com.stranger.payment.authentication.infrastructure.persistence.enums.OtpPurpose;

public record OtpChallengeSnapshot(
        String challengeRef,
        String ftsCustomerRef,
        OtpPurpose purpose,
        String mobileHash
) {}