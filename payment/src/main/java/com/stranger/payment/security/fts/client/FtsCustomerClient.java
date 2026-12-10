package com.stranger.payment.security.fts.client;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import com.stranger.payment.security.fts.auth.FtsTokenManager;
import com.stranger.payment.security.fts.exception.FtsIntegrationException;
import com.stranger.payment.security.fts.properties.FtsProperties;
import com.stranger.payment.security.fts.request.CustomerLookupRequest;
import com.stranger.payment.security.fts.response.CustomerLookupResponse;

@Component
public class FtsCustomerClient {

    private final RestClient restClient;
    private final FtsTokenManager tokenManager;
    private final FtsProperties ftsProperties;

    public FtsCustomerClient(@Qualifier("ftsRestClient") RestClient restClient, FtsTokenManager tokenManager,
            FtsProperties ftsProperties) {
        this.restClient = restClient;
        this.tokenManager = tokenManager;
        this.ftsProperties = ftsProperties;
    }

    public CustomerLookupResponse lookupCustomer(CustomerLookupRequest request) {
        try {
            String accessToken = tokenManager.getAccessToken();
            CustomerLookupResponse response = restClient.post().uri(ftsProperties.getCustomerLookupPath())
                    .contentType(MediaType.APPLICATION_JSON).accept(MediaType.APPLICATION_JSON)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken).body(request).retrieve()
                    .body(CustomerLookupResponse.class);
            if (response == null) {
                throw new FtsIntegrationException("FTS returned an empty customer lookup response");
            }
            return response;

        } catch (RestClientResponseException exception) {
            int statusCode = exception.getStatusCode().value();
            if (statusCode == 401) {
                throw new FtsIntegrationException("FTS rejected the service access token");
            }
            if (statusCode == 403) {
                throw new FtsIntegrationException("Payment Service is not authorized to access FTS customer lookup");
            }
            throw new FtsIntegrationException("FTS customer lookup failed with HTTP status: " + statusCode);
        } catch (ResourceAccessException exception) {
            throw new FtsIntegrationException("Unable to communicate with FTS customer service", exception);
        }
    }
}
