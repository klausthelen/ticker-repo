package com.example.ticker.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.redis.core.RedisHash;

import java.math.BigDecimal;
import java.time.LocalDate;

@RedisHash("ticker")
public class TickerData {

    @Id
    private String ticker;

    private BigDecimal stockValueUsd;

    private BigDecimal dividendYieldPercentage;

    private LocalDate dividendPaymentDate;

    public TickerData() {}

    public TickerData(String ticker,
                      BigDecimal stockValueUsd,
                      BigDecimal dividendYieldPercentage,
                      LocalDate dividendPaymentDate) {
        this.ticker = ticker;
        this.stockValueUsd = stockValueUsd;
        this.dividendYieldPercentage = dividendYieldPercentage;
        this.dividendPaymentDate = dividendPaymentDate;
    }

    public String getTicker() { return ticker; }
    public void setTicker(String ticker) { this.ticker = ticker; }

    public BigDecimal getStockValueUsd() { return stockValueUsd; }
    public void setStockValueUsd(BigDecimal stockValueUsd) { this.stockValueUsd = stockValueUsd; }

    public BigDecimal getDividendYieldPercentage() { return dividendYieldPercentage; }
    public void setDividendYieldPercentage(BigDecimal dividendYieldPercentage) {
        this.dividendYieldPercentage = dividendYieldPercentage;
    }

    public LocalDate getDividendPaymentDate() { return dividendPaymentDate; }
    public void setDividendPaymentDate(LocalDate dividendPaymentDate) {
        this.dividendPaymentDate = dividendPaymentDate;
    }
}
