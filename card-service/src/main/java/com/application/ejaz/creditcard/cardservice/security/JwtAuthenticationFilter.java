package com.application.ejaz.creditcard.cardservice.security;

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
import java.util.Date;
import java.util.List;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final SecretKey userSecretKey;
    private final SecretKey serviceSecretKey;

    public JwtAuthenticationFilter(
            String userSecret,
            String serviceSecret
    ) {

        this.userSecretKey = Keys.hmacShaKeyFor(
                Base64.getDecoder().decode(userSecret)
        );

        this.serviceSecretKey = Keys.hmacShaKeyFor(
                Base64.getDecoder().decode(serviceSecret)
        );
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

                boolean internalRequest =
                        request.getRequestURI()
                                .startsWith("/internal/cards/");

                Claims claims;

                if (internalRequest) {

                    // Verify internal JWT using service signing key
                    claims = Jwts.parser()
                            .verifyWith(serviceSecretKey)
                            .build()
                            .parseSignedClaims(token)
                            .getPayload();

                    String subject = claims.getSubject();
                    String issuer = claims.getIssuer();

                    String tokenType =
                            claims.get("token_type", String.class);

                    String permission =
                            claims.get("permission", String.class);

                    boolean validService =
                            "auth-service".equals(issuer)
                                    && "statement-service".equals(subject)
                                    && claims.getAudience() != null
                                    && claims.getAudience().contains("card-service")
                                    && "SERVICE".equals(tokenType)
                                    && "CARD_STATEMENT_READ".equals(permission)
                                    && claims.getExpiration() != null
                                    && claims.getExpiration().after(new Date());

                    if (validService) {

                        UsernamePasswordAuthenticationToken authentication =
                                new UsernamePasswordAuthenticationToken(
                                        subject,
                                        null,
                                        List.of(
                                                new SimpleGrantedAuthority(
                                                        "PERMISSION_CARD_STATEMENT_READ"
                                                )
                                        )
                                );

                        SecurityContextHolder.getContext()
                                .setAuthentication(authentication);
                    }

                } else {

                    // Verify customer/admin JWT using user signing key
                    claims = Jwts.parser()
                            .verifyWith(userSecretKey)
                            .build()
                            .parseSignedClaims(token)
                            .getPayload();

                    String email = claims.getSubject();
                    String role = claims.get("role", String.class);

                    if (email != null
                            && !email.isBlank()
                            && ("ROLE_CUSTOMER".equals(role)
                            || "ROLE_ADMIN".equals(role))
                            && claims.get("token_type") == null
                            && claims.getExpiration() != null
                            && claims.getExpiration().after(new Date())) {

                        UsernamePasswordAuthenticationToken authentication =
                                new UsernamePasswordAuthenticationToken(
                                        email,
                                        null,
                                        List.of(
                                                new SimpleGrantedAuthority(role)
                                        )
                                );

                        SecurityContextHolder.getContext()
                                .setAuthentication(authentication);
                    }
                }

            } catch (JwtException | IllegalArgumentException ex) {

                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }
}