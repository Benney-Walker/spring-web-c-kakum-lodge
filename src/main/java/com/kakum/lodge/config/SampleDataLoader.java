package com.kakum.lodge.config;

import com.kakum.lodge.dto.BookingRequest;
import com.kakum.lodge.model.Cabin;
import com.kakum.lodge.repository.CabinRepository;
import com.kakum.lodge.service.BookingService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Loads the starter's sample cabins and bookings into an empty database. Bookings go
 * through the service so they are priced and get a history entry like any other.
 */
@Component
@RequiredArgsConstructor
public class SampleDataLoader implements ApplicationRunner {

    private final CabinRepository cabins;
    private final BookingService bookingService;

    @Override
    public void run(ApplicationArguments args) {
        if (cabins.count() > 0) {
            return;
        }

        Cabin canopy = cabins.save(
                new Cabin(null, "Canopy", 2, new BigDecimal("650.00"))
        );

        Cabin riverside = cabins.save(
                new Cabin(null, "Riverside", 4, new BigDecimal("900.00"))
        );

        cabins.save(
                new Cabin(null, "Forest Family", 6, new BigDecimal("1200.00"))
        );

        bookingService.create(
                new BookingRequest(riverside.getId(), LocalDate.of(2026, 12, 20),
                LocalDate.of(2026, 12, 23), 3, "Efua Sarpong", "0246677889")
        );

        bookingService.create(
                new BookingRequest(canopy.getId(), LocalDate.of(2026, 12, 27),
                LocalDate.of(2026, 12, 29), 2, "Kwame Owusu", "0201234567")
        );
    }
}
