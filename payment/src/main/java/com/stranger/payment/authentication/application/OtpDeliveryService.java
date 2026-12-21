package com.stranger.payment.authentication.application;

public interface OtpDeliveryService {
    void sendOtp(String trustedDestination,String otp);
}