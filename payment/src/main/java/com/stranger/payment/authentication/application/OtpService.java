package com.stranger.payment.authentication.application;

import com.stranger.payment.authentication.api.request.OtpRequest;
import com.stranger.payment.authentication.api.request.OtpResendRequest;
import com.stranger.payment.authentication.api.request.OtpVerificationRequest;
import com.stranger.payment.authentication.api.response.OtpResponse;
import com.stranger.payment.authentication.api.response.OtpVerificationResponse;

public interface OtpService {
    OtpResponse requestOtp(OtpRequest request);
    OtpVerificationResponse verifyOtp(OtpVerificationRequest request);
    OtpResponse resendOtp(OtpResendRequest request);
}
