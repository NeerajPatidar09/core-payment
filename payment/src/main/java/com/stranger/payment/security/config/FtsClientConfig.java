package com.stranger.payment.security.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import com.stranger.payment.security.fts.properties.FtsProperties;

@Configuration
@EnableConfigurationProperties(FtsProperties.class)
public class FtsClientConfig {

    @Bean
    public RestClient ftsRestClient(FtsProperties properties) {

        return RestClient.builder()
                .baseUrl(properties.getBaseUrl())
                .build();
    }
}
