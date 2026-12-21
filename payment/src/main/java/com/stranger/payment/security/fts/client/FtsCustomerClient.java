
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
import com.stranger.payment.security.fts.request.CustomerOtpDeliveryRequest;
import com.stranger.payment.security.fts.response.CustomerLookupResponse;
import com.stranger.payment.security.fts.response.CustomerOtpDeliveryResponse;

@Component
public class FtsCustomerClient {

    private final RestClient restClient;
    private final FtsTokenManager tokenManager;
    private final FtsProperties ftsProperties;

    public FtsCustomerClient(
            @Qualifier("ftsRestClient") RestClient restClient,
            FtsTokenManager tokenManager,
            FtsProperties ftsProperties) {

        this.restClient = restClient;
        this.tokenManager = tokenManager;
        this.ftsProperties = ftsProperties;
    }

    // --------------------------------------------------
    // CUSTOMER LOOKUP
    // --------------------------------------------------

    public CustomerLookupResponse lookupCustomer(CustomerLookupRequest request) {
        String accessToken = tokenManager.getAccessToken();
        try {
            return executeLookup(request, accessToken);

        } catch (RestClientResponseException exception) {

            if (exception.getStatusCode().value() != 401) {
                throw handleLookupResponseException(exception);
            }

            tokenManager.invalidateAccessToken(accessToken);

            String freshAccessToken = tokenManager.getAccessToken();
           
            try {
                return executeLookup(request, freshAccessToken);

            } catch (RestClientResponseException retryException) {
                throw handleLookupResponseException(retryException);

            } catch (ResourceAccessException retryException) {
                throw new FtsIntegrationException(
                        "FTS communication failed during customer lookup retry",
                        retryException);
            }

        } catch (ResourceAccessException exception) {
            throw new FtsIntegrationException(
                    "FTS customer service is currently unavailable",
                    exception,
                    org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    private CustomerLookupResponse executeLookup(CustomerLookupRequest request,String accessToken) {
        CustomerLookupResponse response = restClient.post().uri(ftsProperties.getCustomerLookupPath()).contentType(MediaType.APPLICATION_JSON).accept(MediaType.APPLICATION_JSON).header(HttpHeaders.AUTHORIZATION,"Bearer " + accessToken).body(request).retrieve().body(CustomerLookupResponse.class);
        if (response == null) {
            throw new FtsIntegrationException("FTS returned an empty customer lookup response");
        }
        return response;
    }

    // --------------------------------------------------
    // CUSTOMER OTP DELIVERY
    // --------------------------------------------------

    public CustomerOtpDeliveryResponse deliverCustomerOtp(
            CustomerOtpDeliveryRequest request) {

        String accessToken =
                tokenManager.getOtpDeliveryAccessToken();

        try {
            return executeOtpDelivery(request, accessToken);

        } catch (RestClientResponseException exception) {

            if (exception.getStatusCode().value() != 401) {
                throw handleOtpDeliveryResponseException(exception);
            }

            tokenManager.invalidateOtpDeliveryAccessToken(accessToken);

            String freshAccessToken =
                    tokenManager.getOtpDeliveryAccessToken();

            try {
                return executeOtpDelivery(request, freshAccessToken);

            } catch (RestClientResponseException retryException) {
                throw handleOtpDeliveryResponseException(retryException);

            } catch (ResourceAccessException retryException) {
                throw new FtsIntegrationException(
                        "FTS communication failed during OTP delivery retry",
                        retryException);
            }

        } catch (ResourceAccessException exception) {
            throw new FtsIntegrationException(
                    "FTS OTP delivery service is currently unavailable",
                    exception,
                    org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    private CustomerOtpDeliveryResponse executeOtpDelivery(
            CustomerOtpDeliveryRequest request,
            String accessToken) {

        CustomerOtpDeliveryResponse response = restClient.post()
                .uri(ftsProperties.getCustomerOtpDeliveryPath())
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + accessToken)
                .body(request)
                .retrieve()
                .body(CustomerOtpDeliveryResponse.class);

        if (response == null) {
            throw new FtsIntegrationException(
                    "FTS returned an empty OTP delivery response");
        }

        return response;
    }

    // --------------------------------------------------
    // ERROR HANDLING
    // --------------------------------------------------

    private FtsIntegrationException handleLookupResponseException(
            RestClientResponseException exception) {

        int statusCode = exception.getStatusCode().value();

        if (statusCode == 401) {
            return new FtsIntegrationException(
                    "FTS rejected the access token after customer lookup retry");
        }

        if (statusCode == 403) {
            return new FtsIntegrationException(
                    "Payment Service is not authorized for FTS customer lookup");
        }

        return new FtsIntegrationException(
                "FTS customer lookup failed with HTTP status: " + statusCode);
    }

    private FtsIntegrationException handleOtpDeliveryResponseException(
            RestClientResponseException exception) {

        int statusCode = exception.getStatusCode().value();

        if (statusCode == 401) {
            return new FtsIntegrationException(
                    "FTS rejected the OTP delivery access token after retry");
        }

        if (statusCode == 403) {
            return new FtsIntegrationException(
                    "Payment Service is not authorized for FTS OTP delivery");
        }

        return new FtsIntegrationException(
                "FTS OTP delivery failed with HTTP status: " + statusCode);
    }
}
