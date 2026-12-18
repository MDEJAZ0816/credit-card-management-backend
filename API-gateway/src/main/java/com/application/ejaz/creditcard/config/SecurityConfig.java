package com.application.ejaz.creditcard.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(
            ServerHttpSecurity http) {

        return http
                // Disable CSRF for stateless REST API
                .csrf(csrf -> csrf.disable())

                // Configure public routes
                .authorizeExchange(exchange -> exchange

                        // Public authentication APIs
                        .pathMatchers(
                                "/api/auth/register",
                                "/api/auth/login"
                        ).permitAll()

                        // Public health endpoint
                        .pathMatchers("/actuator/health").permitAll()

                        // Other endpoints temporarily permitted
                        .anyExchange().permitAll()
                )

                // Disable HTTP Basic authentication
                .httpBasic(basic -> basic.disable())

                // Disable default login form
                .formLogin(form -> form.disable())

                .build();
    }
}