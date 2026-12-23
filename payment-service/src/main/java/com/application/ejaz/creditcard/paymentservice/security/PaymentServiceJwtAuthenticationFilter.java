package com.application.ejaz.creditcard.paymentservice.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.util.Base64;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PaymentServiceJwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger logger =
            LoggerFactory.getLogger(PaymentServiceJwtAuthenticationFilter.class);

    private final SecretKey serviceSecretKey;

    public PaymentServiceJwtAuthenticationFilter(String serviceSecret) {
        byte[] keyBytes = Base64.getDecoder().decode(serviceSecret);
        this.serviceSecretKey = Keys.hmacShaKeyFor(keyBytes);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getServletPath()
                .startsWith("/internal/payments/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String authorizationHeader =
                request.getHeader(HttpHeaders.AUTHORIZATION);

        if (authorizationHeader != null
                && authorizationHeader.startsWith("Bearer ")) {

            String token = authorizationHeader.substring(7);

            try {

                Claims claims = Jwts.parser()
                        .verifyWith(serviceSecretKey)
                        .requireIssuer("auth-service")
                        .build()
                        .parseSignedClaims(token)
                        .getPayload();

                String serviceName = claims.getSubject();
                String tokenType = claims.get("token_type", String.class);
                String permission = claims.get("permission", String.class);

                boolean validAudience =
                        claims.getAudience() != null
                                && claims.getAudience().contains("payment-service");

                String grantedAuthority = null;

                // Validate common service JWT requirements
                if ("SERVICE".equals(tokenType)
                        && validAudience
                        && claims.getExpiration() != null) {

                    // ==========================================
                    // PAYMENT SERVICE PERMISSIONS
                    // ==========================================

                    if ("payment-service".equals(serviceName)) {

                        grantedAuthority = switch (permission) {

                            case "PAYMENT_SIMULATE" ->
                                    "PERMISSION_PAYMENT_SIMULATE";

                            case "PAYMENT_SETTLEMENT_PREPARE" ->
                                    "PERMISSION_PAYMENT_SETTLEMENT_PREPARE";

                            case "PAYMENT_CAPTURE_PREPARE" ->
                                    "PERMISSION_PAYMENT_CAPTURE_PREPARE";

                            case "PAYMENT_CAPTURE_READINESS" ->
                                    "PERMISSION_PAYMENT_CAPTURE_READINESS";

                            case "PAYMENT_CAPTURE_RECONCILE" ->
                                    "PERMISSION_PAYMENT_CAPTURE_RECONCILE";

                            case "PAYMENT_CAPTURE_EXECUTE" ->
                                    "PERMISSION_PAYMENT_CAPTURE_EXECUTE";

                            case "PAYMENT_COMPLETE" ->
                                    "PERMISSION_PAYMENT_COMPLETE";

                            // Recover failed payment-to-transaction synchronizations
                            case "PAYMENT_SYNC_RECOVER" ->
                                    "PERMISSION_PAYMENT_SYNC_RECOVER";

                            // Controlled recovery of a verified capture failure
                            case "PAYMENT_CAPTURE_RECOVER" ->
                                    "PERMISSION_PAYMENT_CAPTURE_RECOVER";

                            default -> null;
                        };
                    }

                    // ==========================================
                    // TRANSACTION SERVICE PERMISSIONS
                    // ==========================================

                    else if ("transaction-service".equals(serviceName)
                            && "PAYMENT_VERIFY".equals(permission)) {

                        grantedAuthority = "PERMISSION_PAYMENT_VERIFY";
                    }
                }

                // Create authentication only for authorized service permissions
                if (grantedAuthority != null) {

                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(
                                    serviceName,
                                    null,
                                    List.of(
                                            new SimpleGrantedAuthority(
                                                    grantedAuthority
                                            )
                                    )
                            );

                    SecurityContextHolder.getContext()
                            .setAuthentication(authentication);
                }

            } catch (JwtException | IllegalArgumentException ex) {

                logger.warn(
                        "Payment Service JWT validation failed: {}",
                        ex.getClass().getSimpleName()
                );

                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }
}