package com.stranger.payment.security.config;

import com.stranger.payment.authentication.application.CustomerSessionValidationService;
import com.stranger.payment.authentication.infrastructure.security.CustomerAccessDeniedHandler;
import com.stranger.payment.authentication.infrastructure.security.CustomerAuthenticationEntryPoint;
import com.stranger.payment.authentication.infrastructure.security.CustomerSessionValidationFilter;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@Profile("dev")
public class DevSecurityConfig {

    @Bean
    public SecurityFilterChain devSecurityFilterChain(
            HttpSecurity http,
            CustomerSessionValidationService sessionValidationService,
            CustomerAuthenticationEntryPoint authenticationEntryPoint,
            CustomerAccessDeniedHandler accessDeniedHandler)
            throws Exception {

        CustomerSessionValidationFilter sessionFilter =
                new CustomerSessionValidationFilter(
                        sessionValidationService
                );

        http
            .csrf(csrf -> csrf.disable())

            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )

            .authorizeHttpRequests(auth -> auth

                .requestMatchers("/actuator/health").permitAll()

                // Public customer authentication endpoints
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/v1/auth/otp/request",
                    "/api/v1/auth/otp/verify",
                    "/api/v1/auth/otp/resend",
                    "/api/v1/auth/refresh"
                ).permitAll()

                // Everything else requires authentication
                .anyRequest().authenticated()
            )

            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(Customizer.withDefaults())
                .authenticationEntryPoint(authenticationEntryPoint)
            )

            .addFilterAfter(
                sessionFilter,
                BearerTokenAuthenticationFilter.class
            )

            .exceptionHandling(exception -> exception
                .authenticationEntryPoint(authenticationEntryPoint)
                .accessDeniedHandler(accessDeniedHandler)
            )

            .formLogin(form -> form.disable())
            .httpBasic(basic -> basic.disable());

        return http.build();
    }
}

