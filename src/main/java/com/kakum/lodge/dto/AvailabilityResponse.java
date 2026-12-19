package com.kakum.lodge.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record AvailabilityResponse(Long cabinId,
                                   LocalDate checkIn,
                                   LocalDate checkOut,
                                   boolean available,
                                   long nights,
                                   BigDecimal quotedPrice,
                                   String currency,
                                   List<DateRangeResponse> bookedRanges) {
}
