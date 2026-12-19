package com.kakum.lodge.pricing;

import com.kakum.lodge.model.Cabin;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class StayPriceCalculatorTest {

    private static final Cabin FOREST_FAMILY =
            new Cabin(3L, "Forest Family", 6, new BigDecimal("1200.00"));

    @Test
    void aFlatRateIsTheNightlyRateTimesTheNights() {
        StayPriceCalculator calculator = new StayPriceCalculator(new FlatNightlyRatePolicy());

        BigDecimal price = calculator.priceStay(FOREST_FAMILY,
                LocalDate.of(2027, 1, 8), LocalDate.of(2027, 1, 11));

        assertEquals(new BigDecimal("3600.00"), price);
    }

    @Test
    void aStayAcrossTwoSeasonsPricesEachNightOnItsOwn() {
        StayPriceCalculator calculator = new StayPriceCalculator(new DecemberPeakRatePolicy());

        // Nights of 30 and 31 December at 2400.00, then 1 January at 1200.00.
        BigDecimal price = calculator.priceStay(FOREST_FAMILY,
                LocalDate.of(2026, 12, 30), LocalDate.of(2027, 1, 2));

        assertEquals(new BigDecimal("6000.00"), price);
    }
}
