package com.stranger.payment.security.common.exception;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import com.stranger.payment.security.common.response.ApiResponse;
import com.stranger.payment.security.fts.exception.FtsIntegrationException;

@RestControllerAdvice
public class GlobalExceptionHandler {
        @ExceptionHandler(FtsIntegrationException.class)
        public ResponseEntity<ApiResponse<Void>> handleFtsIntegrationException(FtsIntegrationException exception) {
                return ResponseEntity.status(exception.getStatus()).body(ApiResponse.failure(exception.getMessage()));
        }
}
