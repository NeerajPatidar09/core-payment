package com.stranger.payment.customer.api;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.stranger.payment.customer.application.CustomerService;
import com.stranger.payment.customer.response.CustomerLookupResponse;
import com.stranger.payment.security.common.response.ApiResponse;
import com.stranger.payment.security.fts.request.CustomerLookupRequest;
import com.stranger.payment.security.fts.request.CustomerOtpDeliveryRequest;
import com.stranger.payment.security.fts.response.CustomerOtpDeliveryResponse;

@RestController
@RequestMapping("/api/v1/customers")
public class CustomerController {

        private final CustomerService customerService;

        public CustomerController(CustomerService customerService) {
                this.customerService = customerService;
        }

        @PostMapping("/lookup")
        public ResponseEntity<ApiResponse<CustomerLookupResponse>> lookupCustomer(
                        @Valid @RequestBody CustomerLookupRequest request) {
                CustomerLookupResponse response = customerService.lookupCustomer(request);
                String message = response.found() ? "Customer found" : "Customer not found";
                return ResponseEntity.ok(ApiResponse.success(message, response));
        }

       
}
