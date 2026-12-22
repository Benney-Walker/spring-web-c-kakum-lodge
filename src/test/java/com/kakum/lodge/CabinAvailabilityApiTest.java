package com.kakum.lodge;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// The improvement: GET /api/v2/cabins/{cabinId}/availability.
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
public class CabinAvailabilityApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void aFreeCabinIsAvailableWithAPriceQuote() throws Exception {
        mockMvc.perform(availability("3", "2027-01-08", "2027-01-11"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.nights").value(3))
                .andExpect(jsonPath("$.quotedPrice").value(3600.0))
                .andExpect(jsonPath("$.currency").value("GHS"))
                .andExpect(jsonPath("$.bookedRanges.length()").value(0));
    }

    @Test
    void aBookedCabinShowsTheClashingDatesButNoGuestDetails() throws Exception {
        mockMvc.perform(availability("2", "2026-12-21", "2026-12-22"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false))
                .andExpect(jsonPath("$.bookedRanges[0].checkIn").value("2026-12-20"))
                .andExpect(jsonPath("$.bookedRanges[0].checkOut").value("2026-12-23"))
                .andExpect(jsonPath("$.bookedRanges[0].guestName").doesNotExist());
    }

    @Test
    void checkingCreatesNoBooking() throws Exception {
        mockMvc.perform(availability("3", "2027-01-08", "2027-01-11"));

        mockMvc.perform(get("/api/bookings")).andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void anUnknownCabinIs404() throws Exception {
        mockMvc.perform(availability("99", "2027-01-08", "2027-01-11"))
                .andExpect(status().isNotFound());
    }

    @Test
    void aCheckOutThatIsNotAfterCheckInIs400() throws Exception {
        mockMvc.perform(availability("3", "2027-01-08", "2027-01-08"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.checkOut").exists());
    }

    @Test
    void aMissingDateIs400() throws Exception {
        mockMvc.perform(get("/api/v2/cabins/3/availability").param("checkIn", "2027-01-08"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.checkOut").value("is required"));
    }

    @Test
    void aBadlyFormattedDateIs400() throws Exception {
        mockMvc.perform(availability("3", "08/01/2027", "2027-01-11"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.checkIn").exists());
    }

    private static MockHttpServletRequestBuilder availability(String cabinId, String checkIn,
                                                              String checkOut) {
        return get("/api/v2/cabins/" + cabinId + "/availability")
                .param("checkIn", checkIn)
                .param("checkOut", checkOut);
    }

    @Test
    void aStayThatOverlapsOnlyTheEndOfABookingIsNotAvailable() throws Exception {
        mockMvc.perform(availability("2", "2026-12-22", "2026-12-25"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));
    }
}
