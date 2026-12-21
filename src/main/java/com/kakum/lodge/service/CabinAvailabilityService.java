package com.kakum.lodge.service;

import com.kakum.lodge.dto.AvailabilityResponse;
import com.kakum.lodge.dto.DateRangeResponse;
import com.kakum.lodge.exception.NotFoundException;
import com.kakum.lodge.model.Cabin;
import com.kakum.lodge.pricing.StayPriceCalculator;
import com.kakum.lodge.repository.BookingRepository;
import com.kakum.lodge.repository.CabinRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Lets a guest see if a stay is free, and what it costs, before trying to book it. */
@Service
@RequiredArgsConstructor
public class CabinAvailabilityService {

    private final CabinRepository cabins;
    private final BookingRepository bookings;
    private final StayPriceCalculator priceCalculator;

    @Transactional(readOnly = true)
    public AvailabilityResponse check(Long cabinId, LocalDate checkIn, LocalDate checkOut) {
        StayDateRules.requireCheckOutAfterCheckIn(checkIn, checkOut);

        Cabin cabin = cabins.findById(cabinId).orElseThrow(
                () -> new NotFoundException("Cabin " + cabinId + " not found"));

        List<DateRangeResponse> booked = bookings
                .findByCabinIdAndCheckInBeforeAndCheckOutAfterOrderByCheckInAsc(
                        cabinId, checkOut, checkIn)
                .stream()
                .map(clash -> new DateRangeResponse(clash.getCheckIn(), clash.getCheckOut()))
                .toList();

        BigDecimal quote = priceCalculator.priceStay(cabin, checkIn, checkOut);
        long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
        return new AvailabilityResponse(cabinId, checkIn, checkOut, booked.isEmpty(), nights,
                quote, StayPriceCalculator.CURRENCY, booked);
    }
}
