package com.application.ejaz.creditcard.statementservice.controller;

import com.application.ejaz.creditcard.statementservice.security.SecurityConfig;
import com.application.ejaz.creditcard.statementservice.service.StatementDocumentService;
import com.application.ejaz.creditcard.statementservice.service.StatementService;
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
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StatementController.class)
@Import(SecurityConfig.class)
class StatementControllerTest {
    private static final SecretKey KEY = Jwts.SIG.HS256.key().build();
    @Autowired private MockMvc mvc;
    @MockitoBean private StatementService statements;
    @MockitoBean private StatementDocumentService documents;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret", () -> Base64.getEncoder().encodeToString(KEY.getEncoded()));
    }

    @Test
    void rejectsMissingAuthenticationAndOtherRoles() throws Exception {
        mvc.perform(get("/api/statements")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/statements").header(HttpHeaders.AUTHORIZATION, "Bearer " + token("ROLE_ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void documentUsesAuthenticatedOwnerAndIsNotCacheable() throws Exception {
        when(documents.document("owner@example.test", "statement-id")).thenReturn(new byte[]{1, 2});
        mvc.perform(get("/api/statements/statement-id/document")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("ROLE_CUSTOMER")))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "application/pdf"));
        verify(documents).document("owner@example.test", "statement-id");
    }

    private String token(String role) {
        return Jwts.builder().subject("owner@example.test").claim("role", role)
                .expiration(new Date(System.currentTimeMillis() + 60_000)).signWith(KEY).compact();
    }
}
