package com.stranger.payment.security.fts.response;

public record CustomerLookupResponse(boolean found, String customerRef, String customerName, String maskedMobileNumber,
                String status) {
}
