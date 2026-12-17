package com.stranger.payment.security.fts.exception;

import org.springframework.http.HttpStatus;

public class FtsIntegrationException extends RuntimeException {

    private final HttpStatus status;

    public FtsIntegrationException(String message) {
        super(message);
        this.status = HttpStatus.BAD_GATEWAY;
    }

    public FtsIntegrationException(String message, Throwable cause) {
        super(message, cause);
        this.status = HttpStatus.BAD_GATEWAY;
    }

    public FtsIntegrationException(String message, Throwable cause, HttpStatus status) {
        super(message, cause);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
