package com.stranger.payment.security.fts.auth;

import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.core.OAuth2AuthorizationException;
import org.springframework.stereotype.Component;

import com.stranger.payment.security.fts.exception.FtsIntegrationException;

@Component
public class FtsTokenManager {

    private static final String LOOKUP_REGISTRATION_ID = "fts-client";
    private static final String OTP_REGISTRATION_ID = "fts-otp-client";
    private static final String PRINCIPAL_NAME ="stranger-pay-payment-service";
    private final OAuth2AuthorizedClientManager authorizedClientManager;
    private final OAuth2AuthorizedClientService authorizedClientService;

    public FtsTokenManager(
            OAuth2AuthorizedClientManager authorizedClientManager,
            OAuth2AuthorizedClientService authorizedClientService) {

        this.authorizedClientManager = authorizedClientManager;
        this.authorizedClientService = authorizedClientService;
    }

    public synchronized String getAccessToken() {
        return getAccessToken(LOOKUP_REGISTRATION_ID);
    }

    public synchronized String getOtpDeliveryAccessToken() {
        return getAccessToken(OTP_REGISTRATION_ID);
    }

    private String getAccessToken(String registrationId) {
        try {
            OAuth2AuthorizeRequest authorizeRequest =
                    OAuth2AuthorizeRequest
                            .withClientRegistrationId(registrationId)
                            .principal(PRINCIPAL_NAME)
                            .build();

            OAuth2AuthorizedClient authorizedClient =
                    authorizedClientManager.authorize(authorizeRequest);

            if (authorizedClient == null
                    || authorizedClient.getAccessToken() == null) {
                throw new FtsIntegrationException("Unable to acquire FTS access token");
            }
            return authorizedClient.getAccessToken().getTokenValue();
        } catch (OAuth2AuthorizationException exception) {
            String errorCode = exception.getError().getErrorCode();

    org.slf4j.LoggerFactory
            .getLogger(FtsTokenManager.class)
            .error("FTS OAuth2 authorization failed. Error code: {}",
                    errorCode);
            throw new FtsIntegrationException("FTS service authentication failed");
        }
    }

    public synchronized void invalidateAccessToken(
            String rejectedAccessToken) {

        invalidateAccessToken(
                LOOKUP_REGISTRATION_ID,
                rejectedAccessToken);
    }

    public synchronized void invalidateOtpDeliveryAccessToken(
            String rejectedAccessToken) {

        invalidateAccessToken(
                OTP_REGISTRATION_ID,
                rejectedAccessToken);
    }

    private void invalidateAccessToken(
            String registrationId,
            String rejectedAccessToken) {

        OAuth2AuthorizedClient cachedClient =
                authorizedClientService.loadAuthorizedClient(
                        registrationId,
                        PRINCIPAL_NAME);

        if (cachedClient == null
                || cachedClient.getAccessToken() == null) {
            return;
        }

        String cachedToken =
                cachedClient.getAccessToken().getTokenValue();

        if (cachedToken.equals(rejectedAccessToken)) {
            authorizedClientService.removeAuthorizedClient(
                    registrationId,
                    PRINCIPAL_NAME);
        }
    }
}