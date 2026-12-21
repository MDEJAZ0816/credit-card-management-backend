package com.application.ejaz.creditcard.customerservice.controller;

import com.application.ejaz.creditcard.customerservice.dto.CustomerProfileResponse;
import com.application.ejaz.creditcard.customerservice.security.SecurityConfig;
import com.application.ejaz.creditcard.customerservice.service.CustomerService;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CustomerController.class)
@Import(SecurityConfig.class)
class CustomerControllerTest {

    private static final SecretKey KEY = Jwts.SIG.HS256.key().build();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CustomerService customerService;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret", () -> Base64.getEncoder().encodeToString(KEY.getEncoded()));
    }

    @Test
    void requiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/customers/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsNonCustomerRole() throws Exception {
        mockMvc.perform(get("/api/customers/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("ROLE_ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void retrievesOnlyAuthenticatedCustomersProfile() throws Exception {
        when(customerService.get("customer@example.test")).thenReturn(new CustomerProfileResponse(
                1L, "First", "Last", "customer@example.test", null, null, null, null,
                null, true, null, null));

        mockMvc.perform(get("/api/customers/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("ROLE_CUSTOMER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("customer@example.test"));

        verify(customerService).get("customer@example.test");
    }

    private String token(String role) {
        return Jwts.builder().subject("customer@example.test").claim("role", role)
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(KEY).compact();
    }
}
