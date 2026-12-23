package com.application.ejaz.creditcard.paymentservice.security;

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

                // Apply only to internal payment endpoints
                .securityMatcher("/internal/payments/**")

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

                        // 1. Simulate payment decision
                        .requestMatchers(
                                HttpMethod.POST,
                                "/internal/payments/simulation/*"
                        )
                        .hasAuthority("PERMISSION_PAYMENT_SIMULATE")

                        // 2. Prepare settlement
                        .requestMatchers(
                                HttpMethod.POST,
                                "/internal/payments/settlements/*/prepare"
                        )
                        .hasAuthority(
                                "PERMISSION_PAYMENT_SETTLEMENT_PREPARE"
                        )

                        // 3. Mark settlement CAPTURE_PENDING
                        .requestMatchers(
                                HttpMethod.POST,
                                "/internal/payments/settlements/*/capture-pending"
                        )
                        .hasAuthority(
                                "PERMISSION_PAYMENT_CAPTURE_PREPARE"
                        )

                        // 4. Validate capture readiness
                        .requestMatchers(
                                HttpMethod.GET,
                                "/internal/payments/settlements/*/capture-readiness"
                        )
                        .hasAuthority(
                                "PERMISSION_PAYMENT_CAPTURE_READINESS"
                        )

                        // 5. Reconcile capture state
                        .requestMatchers(
                                HttpMethod.POST,
                                "/internal/payments/settlements/*/reconcile-capture"
                        )
                        .hasAuthority(
                                "PERMISSION_PAYMENT_CAPTURE_RECONCILE"
                        )

                        // 6. Execute credit capture
                        .requestMatchers(
                                HttpMethod.POST,
                                "/internal/payments/settlements/*/execute-capture"
                        )
                        .hasAuthority(
                                "PERMISSION_PAYMENT_CAPTURE_EXECUTE"
                        )

                        // 7. Complete payment after confirmed capture
                        .requestMatchers(
                                HttpMethod.POST,
                                "/internal/payments/*/complete"
                        )
                        .hasAuthority(
                                "PERMISSION_PAYMENT_COMPLETE"
                        )

                        // Transaction Service: Verify completed payment
                        .requestMatchers(
                                HttpMethod.GET,
                                "/internal/payments/transactions/*/verification"
                        )
                        .hasAuthority("PERMISSION_PAYMENT_VERIFY")

                        // Payment Service: Recover failed transaction synchronizations
                        .requestMatchers(
                                HttpMethod.POST,
                                "/internal/payments/synchronization/recover"
                        )
                        .hasAuthority("PERMISSION_PAYMENT_SYNC_RECOVER")

                        // Controlled recovery for verified local capture failure
                        .requestMatchers(
                                HttpMethod.POST,
                                "/internal/payments/recovery/*/restore-capture-pending"
                        )
                        .hasAuthority("PERMISSION_PAYMENT_CAPTURE_RECOVER")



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

                // Internal service JWT authentication
                .addFilterBefore(
                        new PaymentServiceJwtAuthenticationFilter(serviceSecret),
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

                        // Allow internal error dispatches
                        .dispatcherTypeMatchers(DispatcherType.ERROR)
                        .permitAll()

                        // Customer initiates pending payment
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/payments"
                        )
                        .hasAuthority("ROLE_CUSTOMER")

                        // Customer retrieves payment history
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/payments",
                                "/api/payments/**"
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

                // Customer JWT authentication
                .addFilterBefore(
                        new JwtAuthenticationFilter(userSecret),
                        UsernamePasswordAuthenticationFilter.class
                )

                .build();
    }
}