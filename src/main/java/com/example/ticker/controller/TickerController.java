package com.example.ticker.controller;

import com.example.ticker.dto.TickerRequestDTO;
import com.example.ticker.dto.TickerResponseDTO;
import com.example.ticker.service.TickerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1/tickers")
public class TickerController {

    private final TickerService tickerService;

    public TickerController(TickerService tickerService) {
        this.tickerService = tickerService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void upsertTickers(@RequestBody @Valid List<@Valid TickerRequestDTO> requests) {
        tickerService.saveAll(requests);
    }

    @GetMapping
    public List<TickerResponseDTO> getTickers(
            @RequestParam(required = false) String ticker) {
        return tickerService.findAll(Optional.ofNullable(ticker));
    }
}
