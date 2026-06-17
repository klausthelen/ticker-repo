package com.example.ticker.dto;

import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

import java.math.BigDecimal;
import java.time.LocalDate;

public record OrderResponseDTO(
        String ticker,
        Integer amountRequestUsd,
        BigDecimal stockValueUsd,
        BigDecimal dividendYieldPercentage,
        LocalDate dividendPaymentDate,

        @JsonSerialize(using = ToStringSerializer.class)
        BigDecimal fractionalShares,

        @JsonSerialize(using = ToStringSerializer.class)
        BigDecimal expectedDividendUsd
) {}
