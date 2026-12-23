package com.application.ejaz.creditcard.customerservice.security;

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

                // Customer-only endpoints
                .authorizeHttpRequests(auth -> auth

                        // Allow Spring error dispatches
                        .dispatcherTypeMatchers(DispatcherType.ERROR)
                        .permitAll()

                        // Customer profile operations
                        .requestMatchers(
                                "/api/customers/me",
                                "/api/customers/me/**"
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

                // JWT authentication filter
                .addFilterBefore(
                        new JwtAuthenticationFilter(jwtSecret),
                        UsernamePasswordAuthenticationFilter.class
                )

                .build();
    }
}