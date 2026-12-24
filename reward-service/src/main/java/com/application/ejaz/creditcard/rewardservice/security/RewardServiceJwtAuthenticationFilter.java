package com.application.ejaz.creditcard.rewardservice.security;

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

public class RewardServiceJwtAuthenticationFilter
        extends OncePerRequestFilter {

    private final SecretKey serviceSecretKey;
    private static final Logger log =
            LoggerFactory.getLogger(
                    RewardServiceJwtAuthenticationFilter.class
            );

    public RewardServiceJwtAuthenticationFilter(
            String serviceJwtSecret
    ) {

        byte[] keyBytes =
                Base64.getDecoder().decode(serviceJwtSecret);

        this.serviceSecretKey =
                Keys.hmacShaKeyFor(keyBytes);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String authorizationHeader =
                request.getHeader(HttpHeaders.AUTHORIZATION);

        SecurityContextHolder.clearContext();

        if (authorizationHeader != null
                && authorizationHeader.startsWith("Bearer ")) {

            String token =
                    authorizationHeader.substring(7);

            try {

                Claims claims = Jwts.parser()
                        .verifyWith(serviceSecretKey)
                        .requireIssuer("auth-service")
                        .build()
                        .parseSignedClaims(token)
                        .getPayload();

                String serviceName = claims.getSubject();
                String tokenType =
                        claims.get("token_type", String.class);
                String permission =
                        claims.get("permission", String.class);

                boolean validService =
                        "transaction-service".equals(serviceName)
                                && "SERVICE".equals(tokenType)
                                && "REWARD_EARN".equals(permission)
                                && claims.getExpiration() != null
                                && claims.getAudience() != null
                                && claims.getAudience()
                                .contains("reward-service");

                if (validService) {

                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(
                                    serviceName,
                                    null,
                                    List.of(
                                            new SimpleGrantedAuthority(
                                                    "PERMISSION_REWARD_EARN"
                                            )
                                    )
                            );

                    SecurityContextHolder.getContext()
                            .setAuthentication(authentication);
                }
                if (!validService) {
                    log.warn(
                            "Internal service JWT rejected because required claims did not match"
                    );
                }

            } catch (JwtException | IllegalArgumentException ex) {

                SecurityContextHolder.clearContext();

                log.warn(
                        "Internal service JWT validation failed: {}",
                        ex.getClass().getSimpleName()
                );
            }
        }

        filterChain.doFilter(request, response);
    }
}