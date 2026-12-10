package com.stranger.payment.security.fts.auth;

import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.stereotype.Component;

@Component
public class FtsTokenManager {

    private static final String CLIENT_REGISTRATION_ID = "fts-client";
    private static final String PRINCIPAL_NAME = "stranger-pay-payment-service";
    private final OAuth2AuthorizedClientManager authorizedClientManager;

    public FtsTokenManager(OAuth2AuthorizedClientManager authorizedClientManager) {
        this.authorizedClientManager = authorizedClientManager;
    }

    public synchronized String getAccessToken() {
        OAuth2AuthorizeRequest authorizeRequest = OAuth2AuthorizeRequest
                .withClientRegistrationId(CLIENT_REGISTRATION_ID).principal(PRINCIPAL_NAME).build();
        OAuth2AuthorizedClient authorizedClient = authorizedClientManager.authorize(authorizeRequest);
        if (authorizedClient == null || authorizedClient.getAccessToken() == null) {
            throw new IllegalStateException("Unable to acquire FTS access token");
        }
        return authorizedClient.getAccessToken().getTokenValue();
    }
}
