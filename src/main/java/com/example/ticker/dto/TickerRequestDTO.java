package com.example.ticker.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record TickerRequestDTO(

        @NotBlank
        String ticker,

        @NotNull @Positive
        BigDecimal stockValueUsd,

        @NotNull @PositiveOrZero
        BigDecimal dividendYieldPercentage,

        @NotBlank @Pattern(regexp = "\\d{4}-\\d{2}-\\d{2}")
        String dividendPaymentDate
) {}
