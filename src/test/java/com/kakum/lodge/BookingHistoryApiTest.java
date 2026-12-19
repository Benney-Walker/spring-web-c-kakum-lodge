package com.kakum.lodge;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// GET /api/v2/bookings/{id}/history: every write is recorded, v1 writes included.
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
public class BookingHistoryApiTest {

    private static final String BODY = """
            {"cabinId":3,"checkIn":"2027-01-08","checkOut":"2027-01-11","guests":4,
             "guestName":"Nana Asante","phone":"0277001122"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void keepsTheWholeStoryOfACancelledBooking() throws Exception {
        mockMvc.perform(post("/api/v2/bookings").header("Idempotency-Key", "history-1")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated());
        mockMvc.perform(put("/api/bookings/3").contentType(MediaType.APPLICATION_JSON)
                        .content(BODY.replace("\"guests\":4", "\"guests\":6")))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/bookings/3")).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v2/bookings/3/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].action").value("CREATED"))
                .andExpect(jsonPath("$[0].booking.guests").value(4))
                .andExpect(jsonPath("$[1].action").value("UPDATED"))
                .andExpect(jsonPath("$[1].booking.guests").value(6))
                .andExpect(jsonPath("$[2].action").value("CANCELLED"))
                .andExpect(jsonPath("$[2].sequence").value(3));
        mockMvc.perform(get("/api/v2/bookings/3")).andExpect(status().isNotFound());
    }

    @Test
    void recordsABookingMadeThroughV1() throws Exception {
        mockMvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v2/bookings/3/history"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].action").value("CREATED"))
                .andExpect(jsonPath("$[0].booking.totalPrice").value(3600.0));
    }

    @Test
    void theSampleBookingsHaveTheirCreatedEntry() throws Exception {
        mockMvc.perform(get("/api/v2/bookings/1/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].action").value("CREATED"))
                .andExpect(jsonPath("$[0].booking.guestName").value("Efua Sarpong"));
    }

    @Test
    void aBookingThatNeverExistedIs404() throws Exception {
        mockMvc.perform(get("/api/v2/bookings/99/history")).andExpect(status().isNotFound());
    }
}
