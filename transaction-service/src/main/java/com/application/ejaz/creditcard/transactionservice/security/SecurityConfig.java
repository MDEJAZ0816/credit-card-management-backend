package com.application.ejaz.creditcard.transactionservice.security;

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

                // Stateless REST API authentication
                .csrf(csrf -> csrf.disable())

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                // Authorization rules
                .authorizeHttpRequests(auth -> auth

                        // Only authenticated customers can access transactions
                        .requestMatchers(
                                "/api/transactions",
                                "/api/transactions/**"
                        )
                        .hasAuthority("ROLE_CUSTOMER")

                        // Allow health endpoint for monitoring
                        .requestMatchers("/actuator/health")
                        .permitAll()

                        // Deny everything else
                        .anyRequest()
                        .denyAll()
                )

                // Authentication and authorization error handling
                .exceptionHandling(errors -> errors

                        // Missing or invalid authentication -> 401
                        .authenticationEntryPoint(
                                new HttpStatusEntryPoint(
                                        HttpStatus.UNAUTHORIZED
                                )
                        )

                        // Insufficient permissions -> 403
                        .accessDeniedHandler((request, response, exception) ->
                                response.sendError(
                                        HttpStatus.FORBIDDEN.value()
                                )
                        )
                )

                // Disable default login mechanisms
                .httpBasic(basic -> basic.disable())
                .formLogin(form -> form.disable())

                // Register JWT authentication filter
                .addFilterBefore(
                        new JwtAuthenticationFilter(secret),
                        UsernamePasswordAuthenticationFilter.class
                )

                .build();
    }
}