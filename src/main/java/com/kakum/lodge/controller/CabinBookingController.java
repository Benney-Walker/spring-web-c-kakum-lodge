package com.kakum.lodge.controller;

import com.kakum.lodge.dto.ApiError;
import com.kakum.lodge.dto.BookingDetailsResponse;
import com.kakum.lodge.dto.BookingHistoryEntryResponse;
import com.kakum.lodge.dto.BookingOutcome;
import com.kakum.lodge.dto.CabinBookingRequest;
import com.kakum.lodge.service.BookingHistoryService;
import com.kakum.lodge.service.CabinBookingService;
import com.kakum.lodge.service.IdempotencyService;
import com.kakum.lodge.web.ApiV2;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/** Thin by design: every booking rule lives in the service layer. */
@ApiV2
@RestController
@RequestMapping(CabinBookingController.BASE_PATH)
@Tag(name = "Bookings v2", description = "Retry-safe booking that refuses overlapping stays")
public class CabinBookingController {

    static final String BASE_PATH = "/api/v2/bookings";

    private final CabinBookingService bookingService;
    private final BookingHistoryService historyService;

    public CabinBookingController(CabinBookingService bookingService,
                                  BookingHistoryService historyService) {
        this.bookingService = bookingService;
        this.historyService = historyService;
    }

    @PostMapping
    @Operation(summary = "Book a cabin",
            description = "Send a new Idempotency-Key for each new booking and the SAME key "
                    + "when retrying. A retry returns the original booking and creates nothing.")
    @ApiResponse(responseCode = "201", description = "Booking created",
            headers = @Header(name = "Location", description = "URI of the new booking"),
            content = @Content(schema = @Schema(implementation = BookingDetailsResponse.class)))
    @ApiResponse(responseCode = "200",
            description = "Repeat of an earlier request (same key, same details). The original "
                    + "booking is returned and nothing new is created",
            headers = @Header(name = "Location", description = "URI of the original booking"),
            content = @Content(schema = @Schema(implementation = BookingDetailsResponse.class)))
    @ApiResponse(responseCode = "400", description = "Invalid fields, check-out not after "
            + "check-in, unreadable JSON, or a missing, blank or over-long Idempotency-Key",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "The cabin does not exist",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409",
            description = "The cabin is already booked for overlapping dates",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "422",
            description = "This Idempotency-Key was already used with different booking details",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<BookingDetailsResponse> book(
            @Parameter(description = "Client-generated unique value (a UUID is ideal), at most "
                    + "64 characters. Remembered for 24 hours.", required = true,
                    example = "3f1c2b7e-9a4d-4e21-b6f0-5d8c7a1e2f90")
            @RequestHeader(IdempotencyService.HEADER) String idempotencyKey,
            @Valid @RequestBody CabinBookingRequest request) {
        BookingOutcome outcome = bookingService.book(idempotencyKey, request);
        HttpStatus status = outcome.replayed() ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(status)
                .location(locationOf(outcome.booking().id()))
                .body(outcome.booking());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Fetch one booking, including its price")
    @ApiResponse(responseCode = "200", description = "The booking",
            content = @Content(schema = @Schema(implementation = BookingDetailsResponse.class)))
    @ApiResponse(responseCode = "400", description = "The id is not a number",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "No current booking with this id",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public BookingDetailsResponse get(@PathVariable Long id) {
        return bookingService.get(id);
    }

    @GetMapping("/{id}/history")
    @Operation(summary = "Every recorded change to a booking, oldest first",
            description = "Includes v1 changes. A cancelled booking keeps its history.")
    @ApiResponse(responseCode = "200", description = "The history entries",
            content = @Content(array = @ArraySchema(
                    schema = @Schema(implementation = BookingHistoryEntryResponse.class))))
    @ApiResponse(responseCode = "400", description = "The id is not a number",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "The booking never existed",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public List<BookingHistoryEntryResponse> history(@PathVariable Long id) {
        return historyService.historyFor(id);
    }

    private static URI locationOf(Long id) {
        return ServletUriComponentsBuilder.fromCurrentContextPath()
                .path(BASE_PATH + "/{id}")
                .buildAndExpand(id)
                .toUri();
    }
}
