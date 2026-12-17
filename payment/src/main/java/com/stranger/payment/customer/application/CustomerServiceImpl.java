package com.stranger.payment.customer.application;

// import com.stranger.payment.integration.fts.dto.CustomerLookupResponse as FtsLookupResponse;

import org.springframework.stereotype.Service;

import com.stranger.payment.customer.response.CustomerLookupResponse;
import com.stranger.payment.security.fts.client.FtsCustomerClient;
import com.stranger.payment.security.fts.request.CustomerLookupRequest;

@Service
public class CustomerServiceImpl implements CustomerService {

    private final FtsCustomerClient ftsCustomerClient;

    public CustomerServiceImpl(FtsCustomerClient ftsCustomerClient) {
        this.ftsCustomerClient = ftsCustomerClient;
    }

    @Override
    public CustomerLookupResponse lookupCustomer(CustomerLookupRequest request) {

        com.stranger.payment.security.fts.response.CustomerLookupResponse ftsResponse = ftsCustomerClient
                .lookupCustomer(request);
        return new CustomerLookupResponse(
                ftsResponse.found(),
                ftsResponse.customerRef(),
                ftsResponse.customerName(),
                ftsResponse.maskedMobileNumber(),
                ftsResponse.status());
    }
}
