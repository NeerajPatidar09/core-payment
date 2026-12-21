
package com.stranger.payment.security.fts.response;

public record CustomerOtpDeliveryResponse(
        boolean accepted,
        String message
) {}
