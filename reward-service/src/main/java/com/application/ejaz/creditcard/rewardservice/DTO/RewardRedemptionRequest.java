package com.application.ejaz.creditcard.rewardservice.DTO;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RewardRedemptionRequest(

        @Min(
                value = 1,
                message = "Redemption points must be greater than zero"
        )
        @Max(
                value = 1000000,
                message = "Redemption points cannot exceed 1000000 per request"
        )
        long points,

        @NotBlank(message = "Redemption type is required")
        @Pattern(
                regexp = "CASHBACK|VOUCHER|GIFT_CARD",
                message = "Redemption type must be CASHBACK, VOUCHER or GIFT_CARD"
        )
        String redemptionType,

        @NotBlank(message = "Idempotency key is required")
        @Size(
                min = 8,
                max = 100,
                message = "Idempotency key must contain between 8 and 100 characters"
        )
        String idempotencyKey

) {
}