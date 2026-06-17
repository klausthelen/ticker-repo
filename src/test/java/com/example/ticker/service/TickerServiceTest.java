package com.example.ticker.service;

import com.example.ticker.dto.OrderRequestDTO;
import com.example.ticker.dto.OrderResponseDTO;
import com.example.ticker.dto.TickerRequestDTO;
import com.example.ticker.dto.TickerResponseDTO;
import com.example.ticker.exception.TickerNotFoundException;
import com.example.ticker.model.TickerData;
import com.example.ticker.repository.TickerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TickerServiceTest {

    @Mock
    private TickerRepository tickerRepository;

    @InjectMocks
    private TickerService tickerService;

    private TickerData voo;
    private TickerData aapl;

    @BeforeEach
    void setUp() {
        voo = new TickerData("VOO",
                new BigDecimal("520.75"),
                new BigDecimal("1.32"),
                LocalDate.of(2026, 6, 30));

        aapl = new TickerData("AAPL",
                new BigDecimal("213.50"),
                new BigDecimal("0.52"),
                LocalDate.of(2026, 8, 15));
    }

    // ── saveAll ──────────────────────────────────────────────────────────────

    @Test
    void saveAll_shouldPersistAllTickersAsEntities() {
        List<TickerRequestDTO> requests = List.of(
                new TickerRequestDTO("VOO", new BigDecimal("520.75"), new BigDecimal("1.32"), "2026-06-30"),
                new TickerRequestDTO("AAPL", new BigDecimal("213.50"), new BigDecimal("0.52"), "2026-08-15")
        );

        tickerService.saveAll(requests);

        ArgumentCaptor<List<TickerData>> captor = ArgumentCaptor.captor();
        verify(tickerRepository).saveAll(captor.capture());

        List<TickerData> saved = captor.getValue();
        assertThat(saved).hasSize(2);

        TickerData first = saved.get(0);
        assertThat(first.getTicker()).isEqualTo("VOO");
        assertThat(first.getStockValueUsd()).isEqualByComparingTo("520.75");
        assertThat(first.getDividendYieldPercentage()).isEqualByComparingTo("1.32");
        assertThat(first.getDividendPaymentDate()).isEqualTo(LocalDate.of(2026, 6, 30));

        TickerData second = saved.get(1);
        assertThat(second.getTicker()).isEqualTo("AAPL");
        assertThat(second.getStockValueUsd()).isEqualByComparingTo("213.50");
        assertThat(second.getDividendYieldPercentage()).isEqualByComparingTo("0.52");
        assertThat(second.getDividendPaymentDate()).isEqualTo(LocalDate.of(2026, 8, 15));
    }

    @Test
    void saveAll_shouldOverwriteExistingTickerWhenSameIdIsProvided() {
        TickerRequestDTO original = new TickerRequestDTO(
                "VOO", new BigDecimal("520.75"), new BigDecimal("1.32"), "2026-06-30");
        TickerRequestDTO updated = new TickerRequestDTO(
                "VOO", new BigDecimal("535.00"), new BigDecimal("1.40"), "2026-09-30");

        tickerService.saveAll(List.of(original));
        tickerService.saveAll(List.of(updated));

        ArgumentCaptor<List<TickerData>> captor = ArgumentCaptor.captor();
        verify(tickerRepository, org.mockito.Mockito.times(2)).saveAll(captor.capture());

        TickerData lastSaved = captor.getAllValues().get(1).get(0);
        assertThat(lastSaved.getStockValueUsd()).isEqualByComparingTo("535.00");
        assertThat(lastSaved.getDividendYieldPercentage()).isEqualByComparingTo("1.40");
        assertThat(lastSaved.getDividendPaymentDate()).isEqualTo(LocalDate.of(2026, 9, 30));
    }

    @Test
    void saveAll_shouldParsesDividendPaymentDateCorrectly() {
        TickerRequestDTO request = new TickerRequestDTO(
                "VOO", new BigDecimal("520.75"), new BigDecimal("1.32"), "2026-06-30");

        tickerService.saveAll(List.of(request));

        ArgumentCaptor<List<TickerData>> captor = ArgumentCaptor.captor();
        verify(tickerRepository).saveAll(captor.capture());
        assertThat(captor.getValue().get(0).getDividendPaymentDate())
                .isEqualTo(LocalDate.of(2026, 6, 30));
    }

    // ── findAll — no filter ──────────────────────────────────────────────────

    @Test
    void findAll_withNoFilter_shouldReturnAllTickers() {
        when(tickerRepository.findAll()).thenReturn(List.of(voo, aapl));

        List<TickerResponseDTO> result = tickerService.findAll(Optional.empty());

        assertThat(result).hasSize(2);
        assertThat(result).extracting(TickerResponseDTO::ticker)
                .containsExactly("VOO", "AAPL");
    }

    @Test
    void findAll_withNoFilter_shouldMapAllFieldsCorrectly() {
        when(tickerRepository.findAll()).thenReturn(List.of(voo));

        List<TickerResponseDTO> result = tickerService.findAll(Optional.empty());

        TickerResponseDTO dto = result.get(0);
        assertThat(dto.ticker()).isEqualTo("VOO");
        assertThat(dto.stockValueUsd()).isEqualByComparingTo("520.75");
        assertThat(dto.dividendYieldPercentage()).isEqualByComparingTo("1.32");
        assertThat(dto.dividendPaymentDate()).isEqualTo(LocalDate.of(2026, 6, 30));
    }

    @Test
    void findAll_withNoFilter_shouldReturnEmptyListWhenRepositoryIsEmpty() {
        when(tickerRepository.findAll()).thenReturn(List.of());

        List<TickerResponseDTO> result = tickerService.findAll(Optional.empty());

        assertThat(result).isEmpty();
    }

    // ── findAll — with filter ────────────────────────────────────────────────

    @Test
    void findAll_withExactTickerFilter_shouldReturnMatchingTicker() {
        when(tickerRepository.findById("VOO")).thenReturn(Optional.of(voo));

        List<TickerResponseDTO> result = tickerService.findAll(Optional.of("VOO"));

        assertThat(result).hasSize(1);
        assertThat(result.get(0).ticker()).isEqualTo("VOO");
    }

    @Test
    void findAll_withExactTickerFilter_shouldReturnEmptyListWhenTickerNotFound() {
        when(tickerRepository.findById("XYZ")).thenReturn(Optional.empty());

        List<TickerResponseDTO> result = tickerService.findAll(Optional.of("XYZ"));

        assertThat(result).isEmpty();
    }

    @Test
    void findAll_withExactTickerFilter_shouldNotCallFindAll() {
        when(tickerRepository.findById("VOO")).thenReturn(Optional.of(voo));

        tickerService.findAll(Optional.of("VOO"));

        verify(tickerRepository, org.mockito.Mockito.never()).findAll();
    }

    // ── calculateOrder ───────────────────────────────────────────────────────

    @Test
    void calculateOrder_shouldReturnCorrectFractionalSharesAndExpectedDividend() {
        // stockValueUsd=500.00, dividendYieldPercentage=1.5, amountRequestUsd=1000
        // fractionalShares    = 1000 / 500.00                  = 2.0000
        // dividendPerShare    = 500.00 * (1.5 / 100)           = 7.5000
        // expectedDividendUsd = 2.0000 * 7.5000                = 15.0000
        TickerData ticker = new TickerData("VOO",
                new BigDecimal("500.00"),
                new BigDecimal("1.5"),
                LocalDate.of(2026, 6, 30));
        when(tickerRepository.findById("VOO")).thenReturn(Optional.of(ticker));

        OrderResponseDTO result = tickerService.calculateOrder(new OrderRequestDTO("VOO", 1000));

        assertThat(result.fractionalShares())
                .isEqualByComparingTo(new BigDecimal("2.0000"));
        assertThat(result.expectedDividendUsd())
                .isEqualByComparingTo(new BigDecimal("15.0000"));
    }

    @Test
    void calculateOrder_shouldApplyHalfUpRoundingOnFractionalShares() {
        // amountRequestUsd=100, stockValueUsd=3.00
        // exact = 33.333... → rounded HALF_UP to scale 4 → 33.3333
        TickerData ticker = new TickerData("VOO",
                new BigDecimal("3.00"),
                new BigDecimal("2.0"),
                LocalDate.of(2026, 6, 30));
        when(tickerRepository.findById("VOO")).thenReturn(Optional.of(ticker));

        OrderResponseDTO result = tickerService.calculateOrder(new OrderRequestDTO("VOO", 100));

        assertThat(result.fractionalShares())
                .isEqualByComparingTo(new BigDecimal("33.3333"));
    }

    @Test
    void calculateOrder_shouldPopulateAllResponseFieldsFromRepository() {
        when(tickerRepository.findById("VOO")).thenReturn(Optional.of(voo));

        OrderResponseDTO result = tickerService.calculateOrder(new OrderRequestDTO("VOO", 1000));

        assertThat(result.ticker()).isEqualTo("VOO");
        assertThat(result.amountRequestUsd()).isEqualTo(1000);
        assertThat(result.stockValueUsd()).isEqualByComparingTo("520.75");
        assertThat(result.dividendYieldPercentage()).isEqualByComparingTo("1.32");
        assertThat(result.dividendPaymentDate()).isEqualTo(LocalDate.of(2026, 6, 30));
    }

    @Test
    void calculateOrder_shouldUseScaleOfFourOnExpectedDividend() {
        TickerData ticker = new TickerData("VOO",
                new BigDecimal("500.00"),
                new BigDecimal("1.5"),
                LocalDate.of(2026, 6, 30));
        when(tickerRepository.findById("VOO")).thenReturn(Optional.of(ticker));

        OrderResponseDTO result = tickerService.calculateOrder(new OrderRequestDTO("VOO", 1000));

        assertThat(result.expectedDividendUsd().scale()).isEqualTo(4);
        assertThat(result.fractionalShares().scale()).isEqualTo(4);
    }

    @Test
    void calculateOrder_shouldThrowTickerNotFoundExceptionWhenTickerDoesNotExist() {
        when(tickerRepository.findById("XYZ")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> tickerService.calculateOrder(new OrderRequestDTO("XYZ", 1000)))
                .isInstanceOf(TickerNotFoundException.class)
                .hasMessage("Ticker 'XYZ' not found.");
    }
}
