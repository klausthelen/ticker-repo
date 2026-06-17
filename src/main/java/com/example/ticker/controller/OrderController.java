package com.example.ticker.controller;

import com.example.ticker.dto.OrderRequestDTO;
import com.example.ticker.dto.OrderResponseDTO;
import com.example.ticker.service.TickerService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final TickerService tickerService;

    public OrderController(TickerService tickerService) {
        this.tickerService = tickerService;
    }

    @PostMapping
    public OrderResponseDTO createOrder(@RequestBody @Valid OrderRequestDTO request) {
        return tickerService.calculateOrder(request);
    }
}
