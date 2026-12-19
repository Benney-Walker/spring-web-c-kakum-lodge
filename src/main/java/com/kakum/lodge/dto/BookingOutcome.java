package com.kakum.lodge.dto;

/** What happened to a booking request: a new booking, or a replay of an earlier one. */
public record BookingOutcome(BookingDetailsResponse booking, boolean replayed) {

    public static BookingOutcome created(BookingDetailsResponse booking) {
        return new BookingOutcome(booking, false);
    }

    public static BookingOutcome replayed(BookingDetailsResponse booking) {
        return new BookingOutcome(booking, true);
    }
}
