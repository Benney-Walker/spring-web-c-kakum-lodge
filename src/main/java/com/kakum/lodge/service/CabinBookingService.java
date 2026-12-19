package com.kakum.lodge.service;

import com.kakum.lodge.dto.BookingDetailsResponse;
import com.kakum.lodge.dto.BookingOutcome;
import com.kakum.lodge.dto.CabinBookingRequest;
import com.kakum.lodge.exception.BookingConflictException;
import com.kakum.lodge.exception.NotFoundException;
import com.kakum.lodge.model.Booking;
import com.kakum.lodge.model.BookingAction;
import com.kakum.lodge.model.BookingHistoryEntry;
import com.kakum.lodge.model.Cabin;
import com.kakum.lodge.pricing.StayPriceCalculator;
import com.kakum.lodge.repository.BookingRepository;
import com.kakum.lodge.repository.CabinRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

/** The v2 book-a-cabin feature: retry-safe and refuses overlapping stays. */
@Service
@RequiredArgsConstructor
public class CabinBookingService {

    private final CabinRepository cabins;

    private final BookingRepository bookings;

    private final StayPriceCalculator priceCalculator;

    private final IdempotencyService idempotency;

    private final BookingHistoryService history;

    @Transactional
    public BookingOutcome book(String idempotencyKey, CabinBookingRequest request) {
        idempotency.requireValidKey(idempotencyKey);
        StayDateRules.requireCheckOutAfterCheckIn(request.checkIn(), request.checkOut());
        // Locking the cabin row first makes every booking for this cabin, retries included,
        // wait its turn. The key check and overlap check below then cannot race.
        Cabin cabin = cabins.findLockedById(request.cabinId()).orElseThrow(
                () -> new NotFoundException("Cabin " + request.cabinId() + " not found"));
        Optional<BookingHistoryEntry> earlier =
                idempotency.findEarlierBooking(idempotencyKey, request);
        if (earlier.isPresent()) {
            return BookingOutcome.replayed(BookingMapper.toDetails(earlier.get()));
        }
        Booking created = createBooking(cabin, request);
        idempotency.remember(idempotencyKey, created);
        return BookingOutcome.created(BookingMapper.toDetails(created));
    }

    @Transactional(readOnly = true)
    public BookingDetailsResponse get(Long id) {
        return bookings.findById(id)
                .map(BookingMapper::toDetails)
                .orElseThrow(() -> new NotFoundException("Booking " + id + " not found"));
    }

    private Booking createBooking(Cabin cabin, CabinBookingRequest request) {
        requireNoOverlap(cabin.getId(), request);
        BigDecimal price = priceCalculator.priceStay(cabin, request.checkIn(), request.checkOut());
        Booking saved = bookings.save(new Booking(null, cabin.getId(), request.checkIn(),
                request.checkOut(), request.guests(), request.guestName(), request.phone(),
                price));
        history.record(BookingAction.CREATED, saved);
        return saved;
    }

    private void requireNoOverlap(Long cabinId, CabinBookingRequest request) {
        bookings.findByCabinIdAndCheckInBeforeAndCheckOutAfterOrderByCheckInAsc(
                        cabinId, request.checkOut(), request.checkIn())
                .stream()
                .findFirst()
                .ifPresent(clash -> {
                    throw new BookingConflictException("Cabin " + cabinId
                            + " is already booked from " + clash.getCheckIn() + " to "
                            + clash.getCheckOut());
                });
    }
}
