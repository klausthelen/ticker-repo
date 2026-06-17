package com.example.ticker.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TickerResponseDTO(
        String ticker,
        BigDecimal stockValueUsd,
        BigDecimal dividendYieldPercentage,
        LocalDate dividendPaymentDate
) {}
