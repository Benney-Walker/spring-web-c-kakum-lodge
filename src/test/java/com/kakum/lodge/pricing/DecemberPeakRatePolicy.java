package com.kakum.lodge.pricing;

import com.kakum.lodge.model.Cabin;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;

/**
 * A stand-in for the seasonal pricing the lodge plans: December nights cost double.
 * It lives only in the tests, to prove a new policy needs no change anywhere else.
 */
public class DecemberPeakRatePolicy implements NightlyRatePolicy {

    private static final BigDecimal PEAK_MULTIPLIER = new BigDecimal("2");

    @Override
    public BigDecimal rateFor(Cabin cabin, LocalDate night) {
        if (night.getMonth() == Month.DECEMBER) {
            return cabin.getNightlyRate().multiply(PEAK_MULTIPLIER);
        }
        return cabin.getNightlyRate();
    }
}
