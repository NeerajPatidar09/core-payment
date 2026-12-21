package com.stranger.payment.authentication.infrastructure.security;

import com.stranger.payment.authentication.application.CustomerSessionValidationService;
import java.io.IOException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

public class CustomerSessionValidationFilter extends OncePerRequestFilter {

    private final CustomerSessionValidationService sessionValidationService;

    public CustomerSessionValidationFilter(CustomerSessionValidationService sessionValidationService) {
        this.sessionValidationService = sessionValidationService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain filterChain)throws ServletException, IOException {
        Authentication authentication =SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            filterChain.doFilter(request, response);
            return;
        }

        // Reject authenticated principals that are not customer JWTs.
        if (!(authentication instanceof JwtAuthenticationToken jwtAuth)) {
            reject(response);
            return;
        }

        String sessionRef =jwtAuth.getToken().getClaimAsString("session_ref");
        String customerRef =jwtAuth.getToken().getClaimAsString("customer_ref");
        String identityRef = jwtAuth.getToken().getSubject();
        if (sessionRef == null || sessionRef.isBlank()
                || customerRef == null || customerRef.isBlank()
                || identityRef == null || identityRef.isBlank()) {
            reject(response);
            return;
        }

        try {
            boolean active = sessionValidationService.isSessionActive(sessionRef,identityRef,customerRef);
            if (!active) {
                reject(response);
                return;
            }

        } catch (RuntimeException exception) {
            SecurityContextHolder.clearContext();
            response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write("{\"success\":false,\"message\":\"Authentication service temporarily unavailable\"}");
            return;
        }
        filterChain.doFilter(request, response);
    }

    private void reject(HttpServletResponse response) throws IOException {
        SecurityContextHolder.clearContext();
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"success\":false,\"message\":\"Session is invalid or expired\"}");
    }
}
