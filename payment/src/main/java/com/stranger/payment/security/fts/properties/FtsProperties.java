package com.stranger.payment.security.fts.properties;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fts.integration")
public class FtsProperties {

    private String baseUrl;
    private String customerLookupPath;
    private String customerOtpDeliveryPath;

    private Duration connectTimeout = Duration.ofSeconds(3);
    private Duration readTimeout = Duration.ofSeconds(5);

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

    public String getCustomerOtpDeliveryPath() {
        return customerOtpDeliveryPath;
    }

    public void setCustomerOtpDeliveryPath(String customerOtpDeliveryPath) {
        this.customerOtpDeliveryPath = customerOtpDeliveryPath;
    }

    public Duration getConnectTimeout() {
        return connectTimeout;
    }

    public void setConnectTimeout(Duration connectTimeout) {
        this.connectTimeout = connectTimeout;
    }

    public Duration getReadTimeout() {
        return readTimeout;
    }

    public void setReadTimeout(Duration readTimeout) {
        this.readTimeout = readTimeout;
    }
}