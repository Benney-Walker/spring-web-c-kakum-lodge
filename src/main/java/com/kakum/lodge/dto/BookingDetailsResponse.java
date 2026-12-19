package com.kakum.lodge.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BookingDetailsResponse(
        Long id,
        Long cabinId,
        LocalDate checkIn,
        LocalDate checkOut,
        long nights,
        int guests,
        String guestName,
        String phone,
        BigDecimal totalPrice,
        String currency) {
}
