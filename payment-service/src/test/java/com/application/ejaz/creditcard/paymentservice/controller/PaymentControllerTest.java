package com.application.ejaz.creditcard.paymentservice.controller;

import com.application.ejaz.creditcard.paymentservice.security.SecurityConfig;
import com.application.ejaz.creditcard.paymentservice.service.PaymentService;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import javax.crypto.SecretKey;
import java.util.Base64;
import java.util.Date;

import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PaymentController.class)
@Import(SecurityConfig.class)
class PaymentControllerTest {
    private static final SecretKey KEY = Jwts.SIG.HS256.key().build();
    @Autowired private MockMvc mvc;
    @MockitoBean private PaymentService service;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret", () -> Base64.getEncoder().encodeToString(KEY.getEncoded()));
    }

    @Test
    void rejectsMissingAuthenticationAndOtherRoles() throws Exception {
        mvc.perform(get("/api/payments")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/payments").header(HttpHeaders.AUTHORIZATION, "Bearer " + token("ROLE_ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void detailUsesAuthenticatedOwner() throws Exception {
        mvc.perform(get("/api/payments/payment-id")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("ROLE_CUSTOMER")))
                .andExpect(status().isOk());
        verify(service).get("owner@example.test", "payment-id");
    }

    private String token(String role) {
        return Jwts.builder().subject("owner@example.test").claim("role", role)
                .expiration(new Date(System.currentTimeMillis() + 60_000)).signWith(KEY).compact();
    }
}
