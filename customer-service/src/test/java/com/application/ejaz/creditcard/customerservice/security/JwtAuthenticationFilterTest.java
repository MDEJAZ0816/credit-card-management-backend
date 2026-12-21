package com.application.ejaz.creditcard.customerservice.security;

import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import javax.crypto.SecretKey;
import java.util.Base64;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class JwtAuthenticationFilterTest {

    private SecretKey key;
    private JwtAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        key = Jwts.SIG.HS256.key().build();
        filter = new JwtAuthenticationFilter(Base64.getEncoder().encodeToString(key.getEncoded()));
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void authenticatesSignedUnexpiredToken() throws Exception {
        String token = Jwts.builder().subject("customer@example.test")
                .claim("role", "ROLE_CUSTOMER")
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(key).compact();

        filter(token);

        var authentication = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(authentication);
        assertEquals("customer@example.test", authentication.getName());
        assertEquals("ROLE_CUSTOMER", authentication.getAuthorities().iterator().next().getAuthority());
    }

    @Test
    void rejectsExpiredToken() throws Exception {
        String token = Jwts.builder().subject("customer@example.test")
                .claim("role", "ROLE_CUSTOMER")
                .expiration(new Date(System.currentTimeMillis() - 60_000))
                .signWith(key).compact();

        filter(token);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void rejectsTokenWithoutExpiration() throws Exception {
        String token = Jwts.builder().subject("customer@example.test")
                .claim("role", "ROLE_CUSTOMER").signWith(key).compact();

        filter(token);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void rejectsTokenSignedWithAnotherKey() throws Exception {
        String token = Jwts.builder().subject("customer@example.test")
                .claim("role", "ROLE_CUSTOMER")
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Jwts.SIG.HS256.key().build()).compact();

        filter(token);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    private void filter(String token) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());
    }
}
