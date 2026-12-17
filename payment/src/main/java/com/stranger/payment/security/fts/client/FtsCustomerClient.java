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
        String accessToken = tokenManager.getAccessToken();
        try {
            return executeLookup(request, accessToken);
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() != 401) {
                throw handleResponseException(exception);
            }
            // First request returned HTTP 401.
            // Remove the locally cached authorized client.
            tokenManager.invalidateAccessToken(accessToken);
            // Obtain a fresh access token.
            String freshAccessToken = tokenManager.getAccessToken();
            // Retry exactly once.
            try {
                return executeLookup(request, freshAccessToken);
            } catch (RestClientResponseException retryException) {
                throw handleResponseException(retryException);
            } catch (ResourceAccessException retryException) {
                throw new FtsIntegrationException("FTS communication failed during customer lookup retry",
                        retryException);
            }

        } catch (ResourceAccessException exception) {
            throw new FtsIntegrationException("FTS customer service is currently unavailable", exception,
                    org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    private CustomerLookupResponse executeLookup(CustomerLookupRequest request, String accessToken) {
        CustomerLookupResponse response = restClient.post().uri(ftsProperties.getCustomerLookupPath())
                .contentType(MediaType.APPLICATION_JSON).accept(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken).body(request).retrieve()
                .body(CustomerLookupResponse.class);
        if (response == null) {
            throw new FtsIntegrationException("FTS returned an empty customer lookup response");
        }
        return response;
    }

    private FtsIntegrationException handleResponseException(RestClientResponseException exception) {
        int statusCode = exception.getStatusCode().value();
        if (statusCode == 401) {
            return new FtsIntegrationException("FTS rejected the access token after retry");
        }
        if (statusCode == 403) {
            return new FtsIntegrationException("Payment Service is not authorized to access FTS customer lookup");
        }
        return new FtsIntegrationException("FTS customer lookup failed with HTTP status: " + statusCode);
    }
}
