package com.application.ejaz.creditcard.transactionservice.security;

import jakarta.servlet.DispatcherType;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    // ==========================================
    // 1. INTERNAL SERVICE SECURITY
    // ==========================================

    @Bean
    @Order(1)
    public SecurityFilterChain internalSecurityFilterChain(
            HttpSecurity http,
            @Value("${app.jwt.service-secret}") String serviceSecret
    ) throws Exception {

        return http

                // Apply only to internal transaction endpoints
                .securityMatcher("/internal/transactions/**")

                .csrf(csrf -> csrf.disable())

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .authorizeHttpRequests(auth -> auth

                        // Allow internal error dispatches
                        .dispatcherTypeMatchers(DispatcherType.ERROR)
                        .permitAll()

                        // Payment Service: Complete verified purchase
                        .requestMatchers(
                                HttpMethod.POST,
                                "/internal/transactions/*/complete"
                        )
                        .hasAuthority(
                                "PERMISSION_TRANSACTION_COMPLETE"
                        )

                        // Statement Service: Read completed transactions
                        .requestMatchers(
                                HttpMethod.GET,
                                "/internal/transactions/cards/*/statement"
                        )
                        .hasAuthority("PERMISSION_TRANSACTION_STATEMENT_READ")

                        // Reward Service: Verify individual transactions
                        .requestMatchers(
                                HttpMethod.GET,
                                "/internal/transactions/*/reward-verification"
                        )
                        .hasAuthority("PERMISSION_TRANSACTION_REWARD_READ")

                        // Deny all other internal operations
                        .anyRequest()
                        .denyAll()
                )

                .exceptionHandling(errors -> errors

                        .authenticationEntryPoint(
                                new HttpStatusEntryPoint(
                                        HttpStatus.UNAUTHORIZED
                                )
                        )

                        .accessDeniedHandler(
                                (request, response, exception) ->
                                        response.sendError(
                                                HttpStatus.FORBIDDEN.value()
                                        )
                        )
                )

                .httpBasic(basic -> basic.disable())
                .formLogin(form -> form.disable())

                // Dedicated internal service JWT authentication
                .addFilterBefore(
                        new TransactionServiceJwtAuthenticationFilter(
                                serviceSecret
                        ),
                        UsernamePasswordAuthenticationFilter.class
                )

                .build();
    }

    // ==========================================
    // 2. CUSTOMER SECURITY
    // ==========================================

    @Bean
    @Order(2)
    public SecurityFilterChain userSecurityFilterChain(
            HttpSecurity http,
            @Value("${app.jwt.secret}") String userSecret
    ) throws Exception {

        return http

                .csrf(csrf -> csrf.disable())

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .authorizeHttpRequests(auth -> auth

                        // Allow Spring Boot to handle internal errors
                        .dispatcherTypeMatchers(DispatcherType.ERROR)
                        .permitAll()

                        // Customer transaction APIs
                        .requestMatchers(
                                "/api/transactions",
                                "/api/transactions/**"
                        )
                        .hasAuthority("ROLE_CUSTOMER")

                        // Public health endpoint
                        .requestMatchers("/actuator/health")
                        .permitAll()

                        // Deny everything else
                        .anyRequest()
                        .denyAll()
                )

                .exceptionHandling(errors -> errors

                        .authenticationEntryPoint(
                                new HttpStatusEntryPoint(
                                        HttpStatus.UNAUTHORIZED
                                )
                        )

                        .accessDeniedHandler(
                                (request, response, exception) ->
                                        response.sendError(
                                                HttpStatus.FORBIDDEN.value()
                                        )
                        )
                )

                .httpBasic(basic -> basic.disable())
                .formLogin(form -> form.disable())

                // Existing customer JWT authentication
                .addFilterBefore(
                        new JwtAuthenticationFilter(userSecret),
                        UsernamePasswordAuthenticationFilter.class
                )

                .build();
    }
}