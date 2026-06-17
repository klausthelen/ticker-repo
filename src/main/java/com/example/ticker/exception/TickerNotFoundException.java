package com.example.ticker.exception;

public class TickerNotFoundException extends RuntimeException {

    public TickerNotFoundException(String ticker) {
        super("Ticker '" + ticker + "' not found.");
    }
}
