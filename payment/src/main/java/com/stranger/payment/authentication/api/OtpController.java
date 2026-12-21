package com.stranger.payment.authentication.api;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.stranger.payment.authentication.api.request.OtpRequest;
import com.stranger.payment.authentication.api.request.OtpResendRequest;
import com.stranger.payment.authentication.api.request.OtpVerificationRequest;
import com.stranger.payment.authentication.api.response.OtpResponse;
import com.stranger.payment.authentication.api.response.OtpVerificationResponse;
import com.stranger.payment.authentication.application.OtpService;

@RestController
@RequestMapping("/api/v1/auth/otp")
public class OtpController {

    private final OtpService otpService;

    public OtpController(OtpService otpService) {
        this.otpService = otpService;
    }

    /**
     * Request an OTP for customer login.
     */
    @PostMapping("/request")
    public ResponseEntity<OtpResponse> requestOtp(@Valid @RequestBody OtpRequest request) {
        System.out.println("this is request method .............");
        OtpResponse response = otpService.requestOtp(request);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    /**
     * Verify the OTP and initiate customer authentication.
     */
    @PostMapping("/verify")
    public ResponseEntity<OtpVerificationResponse> verifyOtp(@Valid @RequestBody OtpVerificationRequest request) {
        OtpVerificationResponse response =otpService.verifyOtp(request);
        return ResponseEntity.ok(response);
    }

    /**
     * Resend OTP for an existing challenge.
     */
    @PostMapping("/resend")
    public ResponseEntity<OtpResponse> resendOtp(@Valid @RequestBody OtpResendRequest request) {
        OtpResponse response = otpService.resendOtp(request);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }
}