package com.example.ticker.controller;

import com.example.ticker.model.TickerData;
import com.example.ticker.repository.TickerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class TickerControllerIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @MockitoBean
    private TickerRepository tickerRepository;

    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private TickerData voo;
    private TickerData aapl;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();

        voo = new TickerData("VOO",
                new BigDecimal("520.75"),
                new BigDecimal("1.32"),
                LocalDate.of(2026, 6, 30));

        aapl = new TickerData("AAPL",
                new BigDecimal("213.50"),
                new BigDecimal("0.52"),
                LocalDate.of(2026, 8, 15));
    }

    @Test
    void shouldSaveOrUpdateTickers() throws Exception {
        Map<String, Object> vooEntry = new LinkedHashMap<>();
        vooEntry.put("ticker", "VOO");
        vooEntry.put("stockValueUsd", "520.75");
        vooEntry.put("dividendYieldPercentage", "1.32");
        vooEntry.put("dividendPaymentDate", "2026-06-30");

        Map<String, Object> aaplEntry = new LinkedHashMap<>();
        aaplEntry.put("ticker", "AAPL");
        aaplEntry.put("stockValueUsd", "213.50");
        aaplEntry.put("dividendYieldPercentage", "0.52");
        aaplEntry.put("dividendPaymentDate", "2026-08-15");

        when(tickerRepository.saveAll(any())).thenReturn(List.of(voo, aapl));

        mockMvc.perform(post("/api/v1/tickers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(List.of(vooEntry, aaplEntry))))
                .andExpect(status().isCreated());
    }

    @Test
    void shouldGetAllTickersOrFilter() throws Exception {
        when(tickerRepository.findAll()).thenReturn(List.of(voo, aapl));
        when(tickerRepository.findById("VOO")).thenReturn(Optional.of(voo));

        // Full list — no filter
        mockMvc.perform(get("/api/v1/tickers")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].ticker").value("VOO"))
                .andExpect(jsonPath("$[1].ticker").value("AAPL"));

        // Exact-match filter: ticker=VOO
        mockMvc.perform(get("/api/v1/tickers")
                        .param("ticker", "VOO")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].ticker").value("VOO"))
                .andExpect(jsonPath("$[0].stockValueUsd").value("520.75"))
                .andExpect(jsonPath("$[0].dividendYieldPercentage").value("1.32"))
                .andExpect(jsonPath("$[0].dividendPaymentDate").value("2026-06-30"));
    }

    @Test
    void shouldCalculateDividendsCorrectly() throws Exception {
        // VOO: stockValueUsd=500.00, dividendYieldPercentage=1.5
        // amountRequestUsd=1000
        // fractionalShares = 1000 / 500.00 = 2.0000
        // expectedDividendUsd = 2.0000 * (500.00 * (1.5 / 100)) = 2.0000 * 7.50 = 15.0000
        TickerData vooOrder = new TickerData("VOO",
                new BigDecimal("500.00"),
                new BigDecimal("1.5"),
                LocalDate.of(2026, 6, 30));

        when(tickerRepository.findById("VOO")).thenReturn(Optional.of(vooOrder));

        Map<String, Object> orderRequest = new LinkedHashMap<>();
        orderRequest.put("ticker", "VOO");
        orderRequest.put("amountRequestUsd", 1000);

        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticker").value("VOO"))
                .andExpect(jsonPath("$.fractionalShares").value("2.0000"))
                .andExpect(jsonPath("$.expectedDividendUsd").value("15.0000"));
    }
}
