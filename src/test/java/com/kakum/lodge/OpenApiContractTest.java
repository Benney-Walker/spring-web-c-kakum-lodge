package com.kakum.lodge;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// AFTER
// The published spec must describe the real v2 behaviour, error responses included.
// Read-only and independent of data: the spec is generated from the code, not from bookings,
// so this class can safely share a Spring context with other tests.
@SpringBootTest
@AutoConfigureMockMvc
public class OpenApiContractTest {

    private static final String BOOK = "$.paths['/api/v2/bookings'].post";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void describesEveryOutcomeOfBookingACabin() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(BOOK + ".responses['201'].headers.Location").exists())
                .andExpect(jsonPath(BOOK + ".responses['200']").exists())
                .andExpect(jsonPath(BOOK + ".responses['400']").exists())
                .andExpect(jsonPath(BOOK + ".responses['404']").exists())
                .andExpect(jsonPath(BOOK + ".responses['409']").exists())
                .andExpect(jsonPath(BOOK + ".responses['422']").exists())
                .andExpect(jsonPath(BOOK + ".parameters[0].name").value("Idempotency-Key"))
                .andExpect(jsonPath(BOOK + ".parameters[0].required").value(true));
    }

    @Test
    void describesTheErrorShapeAndTheNewEndpoints() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.components.schemas.ApiError.properties.fields").exists())
                .andExpect(jsonPath("$.paths['/api/v2/bookings/{id}/history'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v2/cabins/{cabinId}/availability'].get")
                        .exists())
                .andExpect(jsonPath("$.paths['/api/bookings'].post").exists());
    }
}
