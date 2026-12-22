package com.application.ejaz.creditcard.fraudservice.controller;

import com.application.ejaz.creditcard.fraudservice.security.SecurityConfig;
import com.application.ejaz.creditcard.fraudservice.service.FraudService;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import javax.crypto.SecretKey;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({FraudController.class, FraudSimulationController.class})
@Import(SecurityConfig.class)
class FraudControllerTest {
    private static final SecretKey KEY = Jwts.SIG.HS256.key().build();
    @Autowired private MockMvc mvc;
    @MockitoBean private FraudService fraud;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret", () -> Base64.getEncoder().encodeToString(KEY.getEncoded()));
    }

    @Test
    void accessRequiresCustomerRoleAndUsesAuthenticatedOwner() throws Exception {
        UUID alert = UUID.randomUUID();
        mvc.perform(get("/api/fraud/alerts")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/fraud/alerts").header(HttpHeaders.AUTHORIZATION, "Bearer " + token("ROLE_ADMIN")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/fraud/alerts/{id}", alert)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("ROLE_CUSTOMER")))
                .andExpect(status().isOk());
        verify(fraud).alert("owner@example.test", alert);
    }

    @Test
    void mutationsAreNotRegisteredWithoutLocalProfile() throws Exception {
        mvc.perform(post("/api/fraud/alerts/{id}/response", UUID.randomUUID())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("ROLE_CUSTOMER"))
                        .header("Idempotency-Key", "key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"response\":\"NOT_RECOGNIZED\"}"))
                .andExpect(status().isNotFound());
    }

    private String token(String role) {
        return Jwts.builder().subject("owner@example.test").claim("role", role)
                .expiration(new Date(System.currentTimeMillis() + 60_000)).signWith(KEY).compact();
    }
}
