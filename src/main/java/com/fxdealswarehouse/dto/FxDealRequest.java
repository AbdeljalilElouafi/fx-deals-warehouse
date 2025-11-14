package com.fxdealswarehouse.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;

public record FxDealRequest(
        @NotBlank(message = "Deal Unique ID is required")
        String dealUniqueId,

        @NotBlank(message = "From Currency ISO code is required")
        @Size(min = 3, max = 3, message = "From Currency must be 3-letter ISO code")
        String fromCurrencyIsoCode,

        @NotBlank(message = "To Currency ISO code is required")
        @Size(min = 3, max = 3, message = "To Currency must be 3-letter ISO code")
        String toCurrencyIsoCode,

        @NotNull(message = "Deal Timestamp is required")
        Instant dealTimestamp,

        @NotNull(message = "Deal Amount is required")
        @Positive(message = "Deal Amount must be positive")
        BigDecimal dealAmount
) {}