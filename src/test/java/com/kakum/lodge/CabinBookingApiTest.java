package com.kakum.lodge;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// POST /api/v2/bookings: the happy path, the retry rules and every error path.
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
public class CabinBookingApiTest {

    private static final String V2_BOOKINGS = "/api/v2/bookings";
    private static final String KEY_HEADER = "Idempotency-Key";
    private static final String KEY = "3f1c2b7e-9a4d-4e21-b6f0-5d8c7a1e2f90";
    private static final int UNPROCESSABLE_CONTENT = 422;

    // Cabin 3 sleeps 6 at 1200.00 a night and has no bookings in the seed data.
    private static final String BODY = """
            {"cabinId":3,"checkIn":"2027-01-08","checkOut":"2027-01-11","guests":4,
             "guestName":"Nana Asante","phone":"0277001122"}
            """;
    // Cabin 2 is booked by Efua Sarpong from 2026-12-20 to 2026-12-23 in the seed data.
    private static final String OVERLAPPING_BODY = """
            {"cabinId":2,"checkIn":"2026-12-21","checkOut":"2026-12-22","guests":2,
             "guestName":"Yaw Mensah","phone":"0244556677"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createsABookingWithLocationAndPrice() throws Exception {
        book(KEY, BODY)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith(V2_BOOKINGS + "/3")))
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.nights").value(3))
                .andExpect(jsonPath("$.totalPrice").value(3600.0))
                .andExpect(jsonPath("$.currency").value("GHS"));
    }

    @Test
    void aRetriedRequestReturnsTheOriginalAndCreatesNoDuplicate() throws Exception {
        book(KEY, BODY).andExpect(status().isCreated());

        book(KEY, BODY)
                .andExpect(status().isOk())
                .andExpect(header().string("Location", endsWith(V2_BOOKINGS + "/3")))
                .andExpect(jsonPath("$.id").value(3));

        mockMvc.perform(get("/api/bookings").param("cabinId", "3"))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void reusingAKeyWithDifferentDetailsIsRefusedAndCreatesNothing() throws Exception {
        book(KEY, BODY).andExpect(status().isCreated());

        book(KEY, BODY.replace("2027-01-11", "2027-01-12"))
                .andExpect(status().is(UNPROCESSABLE_CONTENT))
                .andExpect(jsonPath("$.status").value(UNPROCESSABLE_CONTENT))
                .andExpect(jsonPath("$.message").value(containsString(KEY)));

        mockMvc.perform(get("/api/bookings").param("cabinId", "3"))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void aFailedAttemptCanBeRetriedWithTheSameKey() throws Exception {
        book(KEY, BODY.replace("\"cabinId\":3", "\"cabinId\":99"))
                .andExpect(status().isNotFound());

        book(KEY, BODY).andExpect(status().isCreated());
    }

    @Test
    void refusesOverlappingDatesWith409() throws Exception {
        book(KEY, OVERLAPPING_BODY)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(containsString("2026-12-20")));
    }

    @Test
    void allowsArrivingOnTheDayTheLastGuestLeaves() throws Exception {
        book(KEY, OVERLAPPING_BODY.replace("2026-12-21", "2026-12-23")
                .replace("2026-12-22", "2026-12-25"))
                .andExpect(status().isCreated());
    }

    @Test
    void refusesToOverlapABookingMadeThroughV1() throws Exception {
        mockMvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isCreated());

        book(KEY, BODY).andExpect(status().isConflict());
    }

    @Test
    void aRetryThatLostItsKeyStillCannotDoubleBook() throws Exception {
        book(KEY, BODY).andExpect(status().isCreated());

        book("a-different-key", BODY).andExpect(status().isConflict());
    }

    @Test
    void refusesAnUnknownCabinWith404() throws Exception {
        book(KEY, BODY.replace("\"cabinId\":3", "\"cabinId\":99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Cabin 99 not found"));
    }

    @Test
    void rejectsInvalidFieldsWithFieldLevelDetail() throws Exception {
        book(KEY, "{\"cabinId\":3,\"guests\":0,\"guestName\":\"\",\"phone\":\"abc\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.checkIn").exists())
                .andExpect(jsonPath("$.fields.checkOut").exists())
                .andExpect(jsonPath("$.fields.guests").exists())
                .andExpect(jsonPath("$.fields.guestName").exists())
                .andExpect(jsonPath("$.fields.phone").exists());
    }

    @Test
    void rejectsACheckOutThatIsNotAfterCheckIn() throws Exception {
        book(KEY, BODY.replace("2027-01-11", "2027-01-08"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.checkOut").value("must be after checkIn"));
    }

    @Test
    void rejectsAMissingIdempotencyKey() throws Exception {
        mockMvc.perform(post(V2_BOOKINGS).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields['Idempotency-Key']").value("is required"));
    }

    @Test
    void rejectsABlankIdempotencyKey() throws Exception {
        book("   ", BODY)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields['Idempotency-Key']").value("must not be blank"));
    }

    @Test
    void rejectsAnIdempotencyKeyLongerThan64Characters() throws Exception {
        book("k".repeat(65), BODY)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields['Idempotency-Key']").exists());
    }

    @Test
    void rejectsUnreadableJson() throws Exception {
        book(KEY, BODY.replace("2027-01-08", "not-a-date"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.checkIn").value("has the wrong format"));
    }

    @Test
    void fetchesABookingWithItsPrice() throws Exception {
        mockMvc.perform(get(V2_BOOKINGS + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.guestName").value("Efua Sarpong"))
                .andExpect(jsonPath("$.totalPrice").value(2700.0));
    }

    @Test
    void anUnknownBookingIs404() throws Exception {
        mockMvc.perform(get(V2_BOOKINGS + "/99")).andExpect(status().isNotFound());
    }

    @Test
    void aBookingIdThatIsNotANumberIs400() throws Exception {
        mockMvc.perform(get(V2_BOOKINGS + "/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.id").exists());
    }

    private ResultActions book(String key, String body) throws Exception {
        return mockMvc.perform(post(V2_BOOKINGS).header(KEY_HEADER, key)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void rejectsControlCharactersInTheGuestName() throws Exception {
        book(KEY, BODY.replace("Nana Asante", "Nana\\nAsante"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.guestName")
                        .value("must not contain control characters"));
    }
}
