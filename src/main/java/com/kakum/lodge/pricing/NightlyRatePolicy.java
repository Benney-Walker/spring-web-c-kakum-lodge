package com.kakum.lodge.pricing;

import com.kakum.lodge.model.Cabin;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface NightlyRatePolicy {

    BigDecimal rateFor(Cabin cabin, LocalDate night);
}
