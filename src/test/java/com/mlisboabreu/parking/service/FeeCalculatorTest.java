package com.mlisboabreu.parking.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FeeCalculatorTest {

    private final FeeCalculator calculator = new FeeCalculator(new BigDecimal("8.00"), 15);
    private final Instant entry = Instant.parse("2026-01-10T10:00:00Z");

    @ParameterizedTest(name = "{0} minutes -> R$ {1}")
    @CsvSource({
            "0, 0.00",
            "10, 0.00",
            "15, 0.00",
            "16, 8.00",
            "60, 8.00",
            "61, 16.00",
            "180, 24.00",
            "181, 32.00"
    })
    void chargesStartedHoursAfterFreePeriod(long minutes, String expected) {
        BigDecimal fee = calculator.calculate(entry, entry.plusSeconds(minutes * 60));
        assertEquals(new BigDecimal(expected), fee);
    }

    @Test
    void rejectsExitBeforeEntry() {
        assertThrows(IllegalArgumentException.class,
                () -> calculator.calculate(entry, entry.minusSeconds(1)));
    }
}
