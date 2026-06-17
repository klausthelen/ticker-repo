package com.example.ticker.service;

import com.example.ticker.dto.TickerRequestDTO;
import com.example.ticker.dto.TickerResponseDTO;
import com.example.ticker.model.TickerData;
import com.example.ticker.repository.TickerRepository;
import org.springframework.stereotype.Service;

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

    private TickerResponseDTO toResponseDTO(TickerData entity) {
        return new TickerResponseDTO(
                entity.getTicker(),
                entity.getStockValueUsd(),
                entity.getDividendYieldPercentage(),
                entity.getDividendPaymentDate()
        );
    }
}
