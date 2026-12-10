package com.stranger.payment.security.fts.exception;

public class FtsIntegrationException extends RuntimeException {

    public FtsIntegrationException(String message) {
        super(message);
    }

    public FtsIntegrationException(String message, Throwable cause) {
        super(message, cause);
    }
}
