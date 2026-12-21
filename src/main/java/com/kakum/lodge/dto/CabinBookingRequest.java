package com.kakum.lodge.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@Schema(description = "A guest's request to book one cabin for a date range")
public record CabinBookingRequest(
        @NotNull
        @Schema(example = "3")
        Long cabinId,

        @NotNull
        @Schema(example = "2027-01-08", description = "First night of the stay")
        LocalDate checkIn,

        @NotNull
        @Schema(example = "2027-01-11", description = "Departure day, not a night stayed")
        LocalDate checkOut,

        @Min(1)
        @Max(20)
        @Schema(example = "4")
        int guests,

        @NotBlank
        @Size(max = 100)
        @Pattern(regexp = "[^\\p{Cntrl}]+", message = "must not contain control characters")
        @Schema(example = "Nana Asante") String guestName,

        @NotBlank
        @Pattern(regexp = "\\+?[0-9]{9,15}", message = "must be 9 to 15 digits")
        @Schema(example = "0277001122")
        String phone) {
}
