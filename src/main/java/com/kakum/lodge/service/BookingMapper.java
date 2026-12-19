package com.kakum.lodge.service;

import com.kakum.lodge.dto.BookingDetailsResponse;
import com.kakum.lodge.model.Booking;
import com.kakum.lodge.model.BookingHistoryEntry;
import com.kakum.lodge.pricing.StayPriceCalculator;

import java.time.temporal.ChronoUnit;

/** Turns entities into v2 responses, so entities never leave the service layer. */
public final class BookingMapper {

    private BookingMapper() {
    }

    static BookingDetailsResponse toDetails(Booking booking) {
        return new BookingDetailsResponse(booking.getId(), booking.getCabinId(),
                booking.getCheckIn(), booking.getCheckOut(),
                ChronoUnit.DAYS.between(booking.getCheckIn(), booking.getCheckOut()),
                booking.getGuests(), booking.getGuestName(), booking.getPhone(),
                booking.getTotalPrice(), StayPriceCalculator.CURRENCY);
    }

    static BookingDetailsResponse toDetails(BookingHistoryEntry entry) {
        return new BookingDetailsResponse(entry.getBookingId(), entry.getCabinId(),
                entry.getCheckIn(), entry.getCheckOut(),
                ChronoUnit.DAYS.between(entry.getCheckIn(), entry.getCheckOut()),
                entry.getGuests(), entry.getGuestName(), entry.getPhone(),
                entry.getTotalPrice(), StayPriceCalculator.CURRENCY);
    }
}
