package com.mlisboabreu.parking.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

/**
 * Pricing rule: the first {@code freeMinutes} are free; after that each started hour is charged.
 */
@Component
public class FeeCalculator {

    private final BigDecimal hourlyRate;
    private final Duration freePeriod;

    public FeeCalculator(@Value("${parking.hourly-rate}") BigDecimal hourlyRate,
                         @Value("${parking.free-minutes}") long freeMinutes) {
        this.hourlyRate = hourlyRate;
        this.freePeriod = Duration.ofMinutes(freeMinutes);
    }

    public BigDecimal calculate(Instant entry, Instant exit) {
        if (exit.isBefore(entry)) {
            throw new IllegalArgumentException("Exit time cannot be before entry time");
        }
        Duration stay = Duration.between(entry, exit);
        if (stay.compareTo(freePeriod) <= 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        long startedHours = (stay.toSeconds() + 3599) / 3600;
        return hourlyRate.multiply(BigDecimal.valueOf(startedHours)).setScale(2);
    }
}
