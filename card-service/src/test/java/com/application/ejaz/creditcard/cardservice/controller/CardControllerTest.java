package com.application.ejaz.creditcard.cardservice.controller;

import com.application.ejaz.creditcard.cardservice.dto.CommandResponse;
import com.application.ejaz.creditcard.cardservice.entity.CardStatus;
import com.application.ejaz.creditcard.cardservice.entity.CardType;
import com.application.ejaz.creditcard.cardservice.security.SecurityConfig;
import com.application.ejaz.creditcard.cardservice.service.CardService;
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

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CardController.class)
@Import(SecurityConfig.class)
class CardControllerTest {
    private static final SecretKey KEY = Jwts.SIG.HS256.key().build();
    @Autowired private MockMvc mvc;
    @MockitoBean private CardService service;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret", () -> Base64.getEncoder().encodeToString(KEY.getEncoded()));
    }

    @Test
    void rejectsUnauthenticatedAndNonCustomerRequests() throws Exception {
        mvc.perform(get("/api/cards")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/cards").header(HttpHeaders.AUTHORIZATION, "Bearer " + token("ROLE_ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void requestUsesPrincipalAndRequiresKeyAndValidBody() throws Exception {
        String bearer = "Bearer " + token("ROLE_CUSTOMER");
        mvc.perform(post("/api/cards/requests").header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"VIRTUAL\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/cards/requests").header(HttpHeaders.AUTHORIZATION, bearer)
                        .header("Idempotency-Key", "key").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        when(service.issue("owner@example.test", "key", CardType.VIRTUAL))
                .thenReturn(new CommandResponse("card-id", CardStatus.ISSUED));
        mvc.perform(post("/api/cards/requests").header(HttpHeaders.AUTHORIZATION, bearer)
                        .header("Idempotency-Key", "key").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"VIRTUAL\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.cardId").value("card-id"));
        verify(service).issue("owner@example.test", "key", CardType.VIRTUAL);
    }

    private String token(String role) {
        return Jwts.builder().subject("owner@example.test").claim("role", role)
                .expiration(new Date(System.currentTimeMillis() + 60_000)).signWith(KEY).compact();
    }
}
