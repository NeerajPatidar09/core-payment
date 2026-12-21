package com.stranger.payment.authentication.application;

public interface CustomerSessionValidationService {
    boolean isSessionActive(String sessionRef,String identityRef,String customerRef);
}