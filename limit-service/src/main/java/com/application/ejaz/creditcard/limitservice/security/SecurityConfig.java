package com.application.ejaz.creditcard.limitservice.security;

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

                // Apply only to internal Limit Service endpoints
                .securityMatcher("/internal/limits/**")

                .csrf(csrf -> csrf.disable())

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .authorizeHttpRequests(auth -> auth

                        // Transaction Service: Reserve credit
                        // Allow Spring Boot to return the original error response
                        .dispatcherTypeMatchers(DispatcherType.ERROR)
                        .permitAll()
                        .requestMatchers(
                                HttpMethod.POST,
                                "/internal/limits/reserve"
                        )
                        .hasAuthority("PERMISSION_LIMIT_RESERVE")

                        // Payment Service: Read reservation details
                        .requestMatchers(
                                HttpMethod.GET,
                                "/internal/limits/reservations/*"
                        )
                        .hasAuthority("PERMISSION_LIMIT_RESERVATION_READ")

                        // Payment Service: Capture reserved credit
                        .requestMatchers(
                                HttpMethod.POST,
                                "/internal/limits/capture/*"
                        )
                        .hasAuthority("PERMISSION_LIMIT_CAPTURE")

                        // Release remains blocked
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
                        new ServiceJwtAuthenticationFilter(serviceSecret),
                        UsernamePasswordAuthenticationFilter.class
                )

                .build();
    }

    // ==========================================
    // 2. CUSTOMER AND ADMIN SECURITY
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

                        // ADMIN: Assign credit limits
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/limits/assign"
                        )
                        .hasAuthority("ROLE_ADMIN")

                        // CUSTOMER: View owned credit limits
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/limits",
                                "/api/limits/cards/*"
                        )
                        .hasAuthority("ROLE_CUSTOMER")

                        // Public health endpoint
                        .requestMatchers("/actuator/health")
                        .permitAll()

                        // Deny all other requests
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

                // Existing customer/admin JWT authentication
                .addFilterBefore(
                        new JwtAuthenticationFilter(userSecret),
                        UsernamePasswordAuthenticationFilter.class
                )

                .build();
    }
}