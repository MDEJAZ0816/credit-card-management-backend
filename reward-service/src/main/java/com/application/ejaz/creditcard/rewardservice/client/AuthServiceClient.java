package com.application.ejaz.creditcard.rewardservice.client;

import com.application.ejaz.creditcard.rewardservice.DTO.ServiceTokenRequest;
import com.application.ejaz.creditcard.rewardservice.DTO.ServiceTokenResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class AuthServiceClient {

    private final RestClient restClient;
    private final String rewardServiceCredential;

    public AuthServiceClient(
            RestClient.Builder restClientBuilder,

            @Value("${app.clients.auth-service-url}")
            String authServiceUrl,

            @Value("${app.service.reward-credential}")
            String rewardServiceCredential
    ) {

        this.restClient = restClientBuilder
                .baseUrl(authServiceUrl)
                .build();

        this.rewardServiceCredential = rewardServiceCredential;
    }

    public ServiceTokenResponse getTransactionRewardReadToken() {

        ServiceTokenRequest request =
                ServiceTokenRequest.forTransactionRewardRead();

        try {

            ServiceTokenResponse response = restClient
                    .post()
                    .uri("/internal/auth/token")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header(
                            "X-Service-Credential",
                            rewardServiceCredential
                    )
                    .body(request)
                    .retrieve()
                    .body(ServiceTokenResponse.class);

            if (response == null) {
                throw new IllegalStateException(
                        "Auth Service returned an empty response"
                );
            }

            response.authorizationHeader();

            return response;

        } catch (RestClientException ex) {

            throw new IllegalStateException(
                    "Unable to obtain Reward Service JWT from Auth Service",
                    ex
            );
        }
    }
}