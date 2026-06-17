package com.example.ticker.service;

import com.example.ticker.dto.OrderRequestDTO;
import com.example.ticker.dto.OrderResponseDTO;
import com.example.ticker.dto.TickerRequestDTO;
import com.example.ticker.dto.TickerResponseDTO;
import com.example.ticker.exception.TickerNotFoundException;
import com.example.ticker.model.TickerData;
import com.example.ticker.repository.TickerRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.StreamSupport;

@Service
public class TickerService {

    private final TickerRepository tickerRepository;

    public TickerService(TickerRepository tickerRepository) {
        this.tickerRepository = tickerRepository;
    }

    public void saveAll(List<TickerRequestDTO> requests) {
        List<TickerData> entities = requests.stream()
                .map(dto -> new TickerData(
                        dto.ticker(),
                        dto.stockValueUsd(),
                        dto.dividendYieldPercentage(),
                        LocalDate.parse(dto.dividendPaymentDate())
                ))
                .toList();
        tickerRepository.saveAll(entities);
    }

    public List<TickerResponseDTO> findAll(Optional<String> tickerFilter) {
        return tickerFilter
                .map(symbol -> tickerRepository.findById(symbol)
                        .stream()
                        .map(this::toResponseDTO)
                        .toList())
                .orElseGet(() -> StreamSupport
                        .stream(tickerRepository.findAll().spliterator(), false)
                        .map(this::toResponseDTO)
                        .toList());
    }

    public OrderResponseDTO calculateOrder(OrderRequestDTO request) {
        TickerData ticker = tickerRepository.findById(request.ticker())
                .orElseThrow(() -> new TickerNotFoundException(request.ticker()));

        BigDecimal amountRequested = BigDecimal.valueOf(request.amountRequestUsd());

        BigDecimal fractionalShares = amountRequested
                .divide(ticker.getStockValueUsd(), 4, RoundingMode.HALF_UP);

        BigDecimal dividendPerShare = ticker.getStockValueUsd()
                .multiply(ticker.getDividendYieldPercentage())
                .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);

        BigDecimal expectedDividendUsd = fractionalShares
                .multiply(dividendPerShare)
                .setScale(4, RoundingMode.HALF_UP);

        return new OrderResponseDTO(
                ticker.getTicker(),
                request.amountRequestUsd(),
                ticker.getStockValueUsd(),
                ticker.getDividendYieldPercentage(),
                ticker.getDividendPaymentDate(),
                fractionalShares,
                expectedDividendUsd
        );
    }

    private TickerResponseDTO toResponseDTO(TickerData entity) {
        return new TickerResponseDTO(
                entity.getTicker(),
                entity.getStockValueUsd(),
                entity.getDividendYieldPercentage(),
                entity.getDividendPaymentDate()
        );
    }
}
