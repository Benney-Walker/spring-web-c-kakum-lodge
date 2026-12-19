package com.kakum.lodge.pricing;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// The whole application with seasonal rates plugged in, and no other code changed.
@SpringBootTest
@AutoConfigureMockMvc
@Import(SeasonalPricingTestConfig.class)
@DirtiesContext
public class SeasonalPricingTest {

    // Nights of 30 and 31 December at 2 x 1200.00, then 1 January at 1200.00.
    private static final String NEW_YEAR_STAY = """
            {"cabinId":3,"checkIn":"2026-12-30","checkOut":"2027-01-02","guests":4,
             "guestName":"Nana Asante","phone":"0277001122"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void aBookingIsPricedBySeasonWithoutChangingTheBookingFeature() throws Exception {
        mockMvc.perform(post("/api/v2/bookings").header("Idempotency-Key", "new-year")
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_YEAR_STAY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalPrice").value(6000.0));
    }

    @Test
    void theAvailabilityQuoteUsesTheSameSeasonalRates() throws Exception {
        mockMvc.perform(get("/api/v2/cabins/3/availability")
                        .param("checkIn", "2026-12-30").param("checkOut", "2027-01-02"))
                .andExpect(jsonPath("$.quotedPrice").value(6000.0));
    }
}
