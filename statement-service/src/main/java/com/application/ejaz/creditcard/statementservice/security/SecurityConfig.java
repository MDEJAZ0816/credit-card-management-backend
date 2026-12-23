package com.application.ejaz.creditcard.statementservice.security;

import jakarta.servlet.DispatcherType;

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
            @Value("${app.jwt.secret}") String jwtSecret
    ) throws Exception {

        return http

                // Stateless JWT authentication
                .csrf(csrf -> csrf.disable())

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                // Customer-only statement APIs
                .authorizeHttpRequests(auth -> auth

                        // Preserve actual application error responses
                        .dispatcherTypeMatchers(DispatcherType.ERROR)
                        .permitAll()

                        // Customer statement operations
                        .requestMatchers(
                                "/api/statements",
                                "/api/statements/**"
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

                // Disable default authentication mechanisms
                .httpBasic(basic -> basic.disable())
                .formLogin(form -> form.disable())

                // Customer JWT authentication
                .addFilterBefore(
                        new JwtAuthenticationFilter(jwtSecret),
                        UsernamePasswordAuthenticationFilter.class
                )

                .build();
    }
}