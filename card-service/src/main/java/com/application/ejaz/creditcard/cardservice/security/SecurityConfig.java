package com.application.ejaz.creditcard.cardservice.security;

import jakarta.servlet.DispatcherType;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.service-secret}") String serviceSecret
    ) throws Exception {

        return http

                // Stateless JWT authentication
                .csrf(csrf -> csrf.disable())

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                // Role and permission-based authorization
                .authorizeHttpRequests(auth -> auth

                        // Preserve actual API errors
                        .dispatcherTypeMatchers(DispatcherType.ERROR)
                        .permitAll()

                        // Internal Statement Service verification
                        .requestMatchers(
                                HttpMethod.GET,
                                "/internal/cards/*/statement-verification"
                        )
                        .hasAuthority("PERMISSION_CARD_STATEMENT_READ")

                        // Admin-only card issuance
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/cards/*/issue"
                        )
                        .hasAuthority("ROLE_ADMIN")

                        // Customer card requests
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/cards/requests"
                        )
                        .hasAuthority("ROLE_CUSTOMER")

                        // Existing customer card operations
                        .requestMatchers(
                                "/api/cards",
                                "/api/cards/**"
                        )
                        .hasAuthority("ROLE_CUSTOMER")

                        // Deny all other requests
                        .anyRequest()
                        .denyAll()
                )

                // Authentication and authorization errors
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

                // Disable default authentication
                .httpBasic(basic -> basic.disable())
                .formLogin(form -> form.disable())

                // Support user and internal service JWTs
                .addFilterBefore(
                        new JwtAuthenticationFilter(secret, serviceSecret),
                        UsernamePasswordAuthenticationFilter.class
                )

                .build();
    }
}