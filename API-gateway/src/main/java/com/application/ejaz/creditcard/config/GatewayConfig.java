package com.application.ejaz.creditcard.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayConfig {

    @Bean
    public RouteLocator routes(RouteLocatorBuilder builder) {

        return builder.routes()

                // Authentication Service
                .route("auth-service", r -> r
                        .path("/api/auth/**")
                        .uri("lb://auth-service")
                )

                // Customer Service
                .route("customer-service", r -> r
                        .path("/api/customers/**")
                        .uri("lb://customer-service")
                )

                // Card Service
                .route("card-service", r -> r
                        .path("/api/cards/**")
                        .uri("lb://card-service")
                )

                // Transaction Service
                .route("transaction-service", r -> r
                        .path("/api/transactions/**")
                        .uri("lb://transaction-service")
                )

                // Payment Service
                .route("payment-service", r -> r
                        .path("/api/payments/**")
                        .uri("lb://payment-service")
                )

                // Statement Service
                .route("statement-service", r -> r
                        .path("/api/statements/**")
                        .uri("lb://statement-service")
                )

                // Limits Service
                .route("limits-service", r -> r
                        .path("/api/limits/**")
                        .uri("lb://limits-service")
                )

                // Rewards Service
                .route("rewards-service", r -> r
                        .path("/api/rewards/**")
                        .uri("lb://rewards-service")
                )

                // Fraud Service
                .route("fraud-service", r -> r
                        .path("/api/fraud/**")
                        .uri("lb://fraud-service")
                )

                // Notification Service
                .route("notification-service", r -> r
                        .path("/api/notifications/**")
                        .uri("lb://notification-service")
                )

                .build();
    }
}