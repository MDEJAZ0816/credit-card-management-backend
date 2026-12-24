package com.application.ejaz.creditcard.transactionservice.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.util.Base64;
import java.util.List;

public class TransactionServiceJwtAuthenticationFilter
        extends OncePerRequestFilter {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    TransactionServiceJwtAuthenticationFilter.class
            );

    private final SecretKey serviceSecretKey;

    public TransactionServiceJwtAuthenticationFilter(String serviceSecret) {

        byte[] keyBytes = Base64.getDecoder().decode(serviceSecret);

        this.serviceSecretKey = Keys.hmacShaKeyFor(keyBytes);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {

        return !request.getServletPath()
                .startsWith("/internal/transactions/");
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
                                && claims.getAudience()
                                .contains("transaction-service");

                String grantedAuthority = null;

                if ("SERVICE".equals(tokenType)
                        && validAudience
                        && claims.getExpiration() != null
                        && permission != null) {

                    // Payment Service permissions
                    if ("payment-service".equals(serviceName)
                            && "TRANSACTION_COMPLETE".equals(permission)) {

                        grantedAuthority =
                                "PERMISSION_TRANSACTION_COMPLETE";
                    }

                    // Statement Service permissions
                    else if ("statement-service".equals(serviceName)
                            && "TRANSACTION_STATEMENT_READ".equals(permission)) {

                        grantedAuthority =
                                "PERMISSION_TRANSACTION_STATEMENT_READ";
                    }

                    // Reward Service permissions
                    else if ("reward-service".equals(serviceName)
                            && "TRANSACTION_REWARD_READ".equals(permission)) {

                        grantedAuthority =
                                "PERMISSION_TRANSACTION_REWARD_READ";
                    }
                }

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
                        "Transaction Service JWT validation failed: {}",
                        ex.getClass().getSimpleName()
                );

                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }
}