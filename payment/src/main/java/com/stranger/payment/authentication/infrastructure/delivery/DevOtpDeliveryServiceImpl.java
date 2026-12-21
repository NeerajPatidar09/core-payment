package com.stranger.payment.authentication.infrastructure.delivery;

import com.stranger.payment.authentication.application.OtpDeliveryService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("dev")
public class DevOtpDeliveryServiceImpl implements OtpDeliveryService {

    private static final Logger log =
            LoggerFactory.getLogger(DevOtpDeliveryServiceImpl.class);

    @Override
    public void sendOtp(String trustedDestination, String otp) {

        if (trustedDestination == null || trustedDestination.isBlank()) {
            throw new IllegalArgumentException(
                    "Trusted OTP destination is required."
            );
        }

        if (otp == null || !otp.matches("^[0-9]{6}$")) {
            throw new IllegalArgumentException(
                    "Invalid OTP format."
            );
        }

        // Never log OTP or the customer's mobile number.
        // Actual SMS integration will be implemented later.

        log.info("Development OTP delivery simulated successfully.");
    }
}
