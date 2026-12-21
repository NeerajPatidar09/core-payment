package com.stranger.payment.payment.infrastructure.persistence.enums;

public enum PaymentStatus {
    CREATED,
    RESERVED,
    PROCESSING,
    COMPLETED,
    FAILED,
    CANCELLED,
    REQUIRES_REVIEW
}