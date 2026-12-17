package com.stranger.payment.customer.application;

import com.stranger.payment.customer.response.CustomerLookupResponse;
import com.stranger.payment.security.fts.request.CustomerLookupRequest;

public interface CustomerService {CustomerLookupResponse lookupCustomer(CustomerLookupRequest request);
}
