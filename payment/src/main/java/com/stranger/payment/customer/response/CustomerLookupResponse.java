package com.stranger.payment.customer.response;

public record CustomerLookupResponse(boolean found, String customerRef, String customerName, String maskedMobileNumber,
                String status) {
}
