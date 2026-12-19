package com.kakum.lodge.pricing;

import com.kakum.lodge.model.Cabin;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

@Component
public class StayPriceCalculator {

    public static final String CURRENCY = "GHS";
    private static final int MONEY_SCALE = 2;

    private final NightlyRatePolicy ratePolicy;

    public StayPriceCalculator(NightlyRatePolicy ratePolicy) {
        this.ratePolicy = ratePolicy;
    }

    /** Prices each night on its own, so a stay that crosses two seasons is priced correctly. */
    public BigDecimal priceStay(Cabin cabin, LocalDate checkIn, LocalDate checkOut) {
        return checkIn.datesUntil(checkOut)
                .map(night -> ratePolicy.rateFor(cabin, night))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }
}
