package com.kakum.lodge.dto;

import com.kakum.lodge.model.BookingAction;

import java.time.Instant;

public record BookingHistoryEntryResponse(
        int sequence,
        BookingAction action,
        Instant recordedAt,
        BookingDetailsResponse booking) {
}
