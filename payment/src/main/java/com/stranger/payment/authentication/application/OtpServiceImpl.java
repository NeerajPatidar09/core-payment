package com.stranger.payment.authentication.application;

import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.stranger.payment.authentication.api.request.OtpRequest;
import com.stranger.payment.authentication.api.request.OtpResendRequest;
import com.stranger.payment.authentication.api.request.OtpVerificationRequest;
import com.stranger.payment.authentication.api.response.OtpChallengeSnapshot;
import com.stranger.payment.authentication.api.response.OtpResponse;
import com.stranger.payment.authentication.api.response.OtpVerificationResponse;
import com.stranger.payment.authentication.config.OtpProperties;
import com.stranger.payment.authentication.infrastructure.persistence.enums.OtpPurpose;
import com.stranger.payment.security.fts.client.FtsCustomerClient;
import com.stranger.payment.security.fts.request.CustomerLookupRequest;
import com.stranger.payment.security.fts.request.CustomerOtpDeliveryRequest;
import com.stranger.payment.security.fts.response.CustomerLookupResponse;
import com.stranger.payment.security.fts.response.CustomerOtpDeliveryResponse;

@Service
public class OtpServiceImpl implements OtpService {

    private final FtsCustomerClient ftsCustomerClient;
    private final OtpGeneratorService otpGeneratorService;
    private final MobileNumberHashService mobileNumberHashService;
    private final OtpChallengePersistenceService persistenceService;
    private final OtpProperties otpProperties;
    private final OtpVerificationPersistenceService verificationPersistenceService;
    private final OtpDeliveryAttemptPersistenceService deliveryAttemptPersistenceService;

    public OtpServiceImpl(
            FtsCustomerClient ftsCustomerClient,
            OtpGeneratorService otpGeneratorService,
            MobileNumberHashService mobileNumberHashService,
            OtpChallengePersistenceService persistenceService,
            OtpProperties otpProperties, OtpVerificationPersistenceService verificationPersistenceService,
            OtpDeliveryAttemptPersistenceService deliveryAttemptPersistenceService) {

        this.ftsCustomerClient = ftsCustomerClient;
        this.otpGeneratorService = otpGeneratorService;
        this.mobileNumberHashService = mobileNumberHashService;
        this.persistenceService = persistenceService;
        this.otpProperties = otpProperties;
        this.verificationPersistenceService = verificationPersistenceService;
        this.deliveryAttemptPersistenceService = deliveryAttemptPersistenceService;
    }

    @Override
    public OtpResponse requestOtp(OtpRequest request) {
        // 1. Verify customer through FTS.
        CustomerLookupResponse customer = ftsCustomerClient
                .lookupCustomer(new CustomerLookupRequest(request.mobileNumber()));
        if (customer == null || !customer.found() || customer.customerRef() == null || customer.customerRef().isBlank()
                || !"ACTIVE".equalsIgnoreCase(customer.status())) {
            throw new IllegalArgumentException("Customer is not eligible for authentication.");
        }
        // 2. Generate references.
        String challengeRef = UUID.randomUUID().toString();
        String deliveryRef = UUID.randomUUID().toString();
        // 3. Generate OTP and hashes.
        String rawOtp = otpGeneratorService.generateOtp();
        String otpHash = otpGeneratorService.hashOtp(challengeRef, rawOtp);
        String mobileHash = mobileNumberHashService.hash(request.mobileNumber());
        Instant expiresAt = Instant.now().plusSeconds(otpProperties.expirySeconds());
        // 4. Persist challenge.
        persistenceService.createChallenge(challengeRef, customer.customerRef(), mobileHash, otpHash,
                OtpPurpose.CUSTOMER_LOGIN, expiresAt);
        // 5. Persist delivery attempt before external HTTP request.
        deliveryAttemptPersistenceService.createAttempt(deliveryRef, challengeRef, otpHash);
        // 6. Build FTS delivery request.
        CustomerOtpDeliveryRequest deliveryRequest = new CustomerOtpDeliveryRequest(deliveryRef, challengeRef,
                customer.customerRef(), rawOtp, OtpPurpose.CUSTOMER_LOGIN);
        // 7. Call FTS.
        CustomerOtpDeliveryResponse deliveryResponse;
        try {
            deliveryResponse = ftsCustomerClient.deliverCustomerOtp(deliveryRequest);
        } catch (RuntimeException exception) {
            // Delivery outcome may be uncertain.
            deliveryAttemptPersistenceService.markUnknown(deliveryRef);
            throw exception;
        }
        // 8. Handle explicit rejection.
        if (!deliveryResponse.accepted()) {
            deliveryAttemptPersistenceService.markRejected(deliveryRef);
            throw new IllegalStateException("OTP delivery was not accepted.");
        }
        // 9. Atomically activate challenge and accept delivery attempt.
        deliveryAttemptPersistenceService.markInitialAccepted(deliveryRef);
        return new OtpResponse(true, "OTP delivery accepted.", challengeRef, otpProperties.expirySeconds());
    }

    @Override
    public OtpVerificationResponse verifyOtp(OtpVerificationRequest request) {
        return verificationPersistenceService.verify(request.challengeRef(), request.otp());
    }

   
@Override
public OtpResponse resendOtp(OtpResendRequest request) {
    // 1. Retrieve challenge information.
    OtpChallengeSnapshot snapshot =persistenceService.getSnapshot(request.challengeRef());
    // 2. Generate replacement OTP.
    String newOtp = otpGeneratorService.generateOtp();
    String newOtpHash = otpGeneratorService.hashOtp(snapshot.challengeRef(),newOtp);
    String deliveryRef = UUID.randomUUID().toString();
    Instant newExpiresAt = Instant.now().plusSeconds(otpProperties.expirySeconds());
    // 3. Validate resend and persist attempt.
    deliveryAttemptPersistenceService.prepareResend(deliveryRef,snapshot.challengeRef(),newOtpHash,otpProperties.maxResends(),otpProperties.resendCooldownSeconds());
    // 4. Send replacement OTP through FTS.
    CustomerOtpDeliveryRequest deliveryRequest =new CustomerOtpDeliveryRequest(deliveryRef,snapshot.challengeRef(),snapshot.ftsCustomerRef(),newOtp,snapshot.purpose());
    CustomerOtpDeliveryResponse deliveryResponse;

    try {
        deliveryResponse =ftsCustomerClient.deliverCustomerOtp(deliveryRequest);
    } catch (RuntimeException exception) {
        deliveryAttemptPersistenceService.markUnknown(deliveryRef);
        throw exception;
    }

    // 5. Handle explicit rejection.
    if (!deliveryResponse.accepted()) {
        deliveryAttemptPersistenceService.markRejected(deliveryRef);
        throw new IllegalStateException("OTP resend delivery was not accepted.");
    }
    // 6. Update challenge and delivery attempt atomically.
    deliveryAttemptPersistenceService.markResendAccepted(deliveryRef,newOtpHash,newExpiresAt,otpProperties.maxResends(),otpProperties.resendCooldownSeconds());
    return new OtpResponse(true,"OTP resend delivery accepted.",snapshot.challengeRef(),otpProperties.expirySeconds());
}


}
