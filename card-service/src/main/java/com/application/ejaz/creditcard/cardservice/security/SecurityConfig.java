package com.application.ejaz.creditcard.cardservice.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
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
            @Value("${app.jwt.secret}") String secret
    ) throws Exception {

        return http

                // Stateless JWT authentication
                .csrf(csrf -> csrf.disable())

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                // Role-based authorization
                .authorizeHttpRequests(auth -> auth

                        // Only administrators can issue cards
                        .requestMatchers(
                                org.springframework.http.HttpMethod.POST,
                                "/api/cards/*/issue"
                        )
                        .hasAuthority("ROLE_ADMIN")

                        // Customers can request cards
                        .requestMatchers(
                                org.springframework.http.HttpMethod.POST,
                                "/api/cards/requests"
                        )
                        .hasAuthority("ROLE_CUSTOMER")

                        // Customers can view and manage their own cards
                        .requestMatchers(
                                "/api/cards",
                                "/api/cards/**"
                        )
                        .hasAuthority("ROLE_CUSTOMER")

                        // Deny everything else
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
                        .accessDeniedHandler((request, response, exception) ->
                                response.sendError(
                                        HttpStatus.FORBIDDEN.value()
                                )
                        )
                )

                // Disable default authentication mechanisms
                .httpBasic(basic -> basic.disable())
                .formLogin(form -> form.disable())

                // JWT authentication filter
                .addFilterBefore(
                        new JwtAuthenticationFilter(secret),
                        UsernamePasswordAuthenticationFilter.class
                )

                .build();
    }
}