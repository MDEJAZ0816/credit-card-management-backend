package com.application.ejaz.creditcard.notificationservice.controller;

import com.application.ejaz.creditcard.notificationservice.security.SecurityConfig;
import com.application.ejaz.creditcard.notificationservice.service.NotificationService;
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
import java.util.UUID;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({NotificationController.class, NotificationSimulationController.class})
@Import(SecurityConfig.class)
class NotificationControllerTest {
    private static final SecretKey KEY = Jwts.SIG.HS256.key().build();
    @Autowired private MockMvc mvc;
    @MockitoBean private NotificationService notifications;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret", () -> Base64.getEncoder().encodeToString(KEY.getEncoded()));
    }

    @Test
    void requiresCustomerAndUsesAuthenticatedOwner() throws Exception {
        UUID id = UUID.randomUUID();
        mvc.perform(get("/api/notifications")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/notifications").header(HttpHeaders.AUTHORIZATION, "Bearer " + token("ROLE_ADMIN")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/notifications/{id}", id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("ROLE_CUSTOMER")))
                .andExpect(status().isOk());
        verify(notifications).detail("owner@example.test", id);
    }

    @Test
    void simulationWritesAreUnavailableOutsideLocalProfile() throws Exception {
        mvc.perform(post("/api/notifications/simulations/{id}/attempts", UUID.randomUUID())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("ROLE_CUSTOMER"))
                        .header("Idempotency-Key", "key"))
                .andExpect(status().isNotFound());
    }

    private String token(String role) {
        return Jwts.builder().subject("owner@example.test").claim("role", role)
                .expiration(new Date(System.currentTimeMillis() + 60_000)).signWith(KEY).compact();
    }
}
