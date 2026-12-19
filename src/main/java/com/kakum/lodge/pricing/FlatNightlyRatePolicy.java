package com.kakum.lodge.pricing;

import com.kakum.lodge.model.Cabin;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;

@Component
public class FlatNightlyRatePolicy implements NightlyRatePolicy {

    @Override
    public BigDecimal rateFor(Cabin cabin, LocalDate night) {
        return cabin.getNightlyRate();
    }
}
