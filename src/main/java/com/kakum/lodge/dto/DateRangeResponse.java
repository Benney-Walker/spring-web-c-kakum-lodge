package com.kakum.lodge.dto;

import java.time.LocalDate;

public record DateRangeResponse(LocalDate checkIn, LocalDate checkOut) {
}
