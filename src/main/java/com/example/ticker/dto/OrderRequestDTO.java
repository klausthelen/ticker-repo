package com.example.ticker.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record OrderRequestDTO(

        @NotBlank
        String ticker,

        @Positive
        Integer amountRequestUsd
) {}
