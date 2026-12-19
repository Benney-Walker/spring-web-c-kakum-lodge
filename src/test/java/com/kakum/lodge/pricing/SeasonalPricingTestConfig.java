package com.kakum.lodge.pricing;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** Swaps in a seasonal rate policy, the only change seasonal pricing should need. */
@TestConfiguration
public class SeasonalPricingTestConfig {

    @Bean
    @Primary
    public NightlyRatePolicy seasonalRatePolicy() {
        return new DecemberPeakRatePolicy();
    }
}
