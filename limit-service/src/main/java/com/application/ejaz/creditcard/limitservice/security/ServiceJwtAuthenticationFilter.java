package com.application.ejaz.creditcard.limitservice.security;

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

public class ServiceJwtAuthenticationFilter extends OncePerRequestFilter {

    private final SecretKey serviceSecretKey;

    public ServiceJwtAuthenticationFilter(String serviceSecret) {
        byte[] keyBytes = Base64.getDecoder().decode(serviceSecret);
        this.serviceSecretKey = Keys.hmacShaKeyFor(keyBytes);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getServletPath().startsWith("/internal/limits/");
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
                                && claims.getAudience().contains("limit-service");

                String authority = null;

                if ("transaction-service".equals(serviceName)
                        && "LIMIT_RESERVE".equals(permission)) {

                    authority = "PERMISSION_LIMIT_RESERVE";

                } else if ("payment-service".equals(serviceName)) {

                    authority = switch (permission) {
                        case "LIMIT_RESERVATION_READ" ->
                                "PERMISSION_LIMIT_RESERVATION_READ";
                        case "LIMIT_CAPTURE" ->
                                "PERMISSION_LIMIT_CAPTURE";
                        case "LIMIT_RELEASE" ->
                                "PERMISSION_LIMIT_RELEASE";
                        default -> null;
                    };
                }

                if (validAudience
                        && "SERVICE".equals(tokenType)
                        && authority != null
                        && claims.getExpiration() != null) {

                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(
                                    serviceName,
                                    null,
                                    List.of(new SimpleGrantedAuthority(authority))
                            );

                    SecurityContextHolder.getContext()
                            .setAuthentication(authentication);
                }

            } catch (JwtException | IllegalArgumentException ex) {
                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }
}