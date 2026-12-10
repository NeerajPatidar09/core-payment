package com.stranger.payment.security.fts.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fts.integration")
public class FtsProperties {

    private String baseUrl;
    private String customerLookupPath;

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getCustomerLookupPath() {
        return customerLookupPath;
    }

    public void setCustomerLookupPath(String customerLookupPath) {
        this.customerLookupPath = customerLookupPath;
    }
}
