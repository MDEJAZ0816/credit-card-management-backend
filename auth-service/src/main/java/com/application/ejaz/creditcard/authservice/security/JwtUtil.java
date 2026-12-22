package com.application.ejaz.creditcard.authservice.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Base64;
import java.util.Date;

@Component
public class JwtUtil {

    private final SecretKey secretKey;
    private final SecretKey serviceSecretKey;
    private final long expiration;

    public JwtUtil(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.service-secret}") String serviceSecret,
            @Value("${app.jwt.expiration}") long expiration
    ) {

        byte[] keyBytes = Base64.getDecoder().decode(secret);
        this.secretKey = Keys.hmacShaKeyFor(keyBytes);

        byte[] serviceKeyBytes = Base64.getDecoder().decode(serviceSecret);
        this.serviceSecretKey = Keys.hmacShaKeyFor(serviceKeyBytes);

        this.expiration = expiration;
    }

    // Existing user token generation - unchanged
    public String generateToken(String email, String role) {

        return Jwts.builder()
                .subject(email)
                .claim("role", role)
                .issuedAt(new Date())
                .expiration(new Date(
                        System.currentTimeMillis() + expiration
                ))
                .signWith(secretKey)
                .compact();
    }

    // Generate short-lived internal service token
    public String generateServiceToken(
            String serviceName,
            String audience,
            String permission
    ) {

        long serviceExpiration = 5 * 60 * 1000;

        return Jwts.builder()
                .issuer("auth-service")
                .subject(serviceName)
                .audience()
                .add(audience)
                .and()
                .claim("token_type", "SERVICE")
                .claim("permission", permission)
                .issuedAt(new Date())
                .expiration(new Date(
                        System.currentTimeMillis() + serviceExpiration
                ))
                .signWith(serviceSecretKey)
                .compact();
    }

    // Extract claims from user JWT
    private Claims extractClaims(String token) {

        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    // Extract email from user token
    public String extractEmail(String token) {
        return extractClaims(token).getSubject();
    }

    // Extract role from user token
    public String extractRole(String token) {
        return extractClaims(token).get("role", String.class);
    }

    // Validate user JWT
    public boolean validateToken(String token) {

        try {
            extractClaims(token);
            return true;

        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }
}