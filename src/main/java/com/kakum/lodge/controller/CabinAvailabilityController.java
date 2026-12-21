package com.kakum.lodge.controller;

import com.kakum.lodge.dto.ApiError;
import com.kakum.lodge.dto.AvailabilityResponse;
import com.kakum.lodge.service.CabinAvailabilityService;
import com.kakum.lodge.web.ApiV2;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@ApiV2
@RestController
@RequestMapping("/api/v2/cabins")
@Tag(name = "Availability v2", description = "Check a stay before booking it")
public class CabinAvailabilityController {

    private final CabinAvailabilityService availabilityService;

    public CabinAvailabilityController(CabinAvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    @GetMapping("/{cabinId}/availability")
    @Operation(summary = "Is this cabin free for these dates, and what would it cost?",
            description = "Read-only. Lists the booked ranges that clash, without guest details.")
    @ApiResponse(responseCode = "200", description = "Availability and a price quote",
            content = @Content(schema = @Schema(implementation = AvailabilityResponse.class)))
    @ApiResponse(responseCode = "400",
            description = "Missing or badly formatted dates, or check-out not after check-in",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "The cabin does not exist",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public AvailabilityResponse availability(
            @PathVariable Long cabinId,
            @Parameter(example = "2027-01-08")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @Parameter(example = "2027-01-11")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut) {
        return availabilityService.check(cabinId, checkIn, checkOut);
    }
}
