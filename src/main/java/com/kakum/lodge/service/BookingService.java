package com.kakum.lodge.service;

import com.kakum.lodge.dto.BookingRequest;
import com.kakum.lodge.dto.BookingResponse;
import com.kakum.lodge.exception.BadRequestException;
import com.kakum.lodge.exception.NotFoundException;
import com.kakum.lodge.model.Booking;
import com.kakum.lodge.model.BookingAction;
import com.kakum.lodge.model.Cabin;
import com.kakum.lodge.pricing.StayPriceCalculator;
import com.kakum.lodge.repository.BookingRepository;
import com.kakum.lodge.repository.CabinRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class BookingService {

    private final BookingRepository bookings;
    private final CabinRepository cabins;
    private final StayPriceCalculator priceCalculator;
    private final BookingHistoryService history;

    public BookingService(BookingRepository bookings, CabinRepository cabins,
                          StayPriceCalculator priceCalculator, BookingHistoryService history) {
        this.bookings = bookings;
        this.cabins = cabins;
        this.priceCalculator = priceCalculator;
        this.history = history;
    }

    public List<BookingResponse> list(Long cabinId) {
        List<Booking> found = cabinId == null
                ? bookings.findAllByOrderByIdAsc() : bookings.findByCabinIdOrderByIdAsc(cabinId);
        return found.stream().map(BookingService::toResponse).toList();
    }

    public BookingResponse get(Long id) { return toResponse(find(id)); }

    @Transactional
    public BookingResponse create(BookingRequest r) {
        checkRequest(r);
        Booking saved = bookings.save(toBooking(null, r));
        history.record(BookingAction.CREATED, saved);
        return toResponse(saved);
    }

    @Transactional
    public BookingResponse update(Long id, BookingRequest r) {
        findLocked(id);
        checkRequest(r);
        Booking saved = bookings.save(toBooking(id, r));
        history.record(BookingAction.UPDATED, saved);
        return toResponse(saved);
    }

    @Transactional
    public void delete(Long id) {
        Booking cancelled = findLocked(id);
        bookings.deleteById(id);
        history.record(BookingAction.CANCELLED, cancelled);
    }

    private void checkRequest(BookingRequest r) {
        if (!cabins.existsById(r.cabinId())) {
            throw new NotFoundException("Cabin " + r.cabinId() + " not found");
        }
        if (!r.checkOut().isAfter(r.checkIn())) {
            throw new BadRequestException("Check-out must be after check-in");
        }
    }

    // v1 responses do not show the price, but it is stored so history is complete.
    private Booking toBooking(Long id, BookingRequest r) {
        Cabin cabin = cabins.findById(r.cabinId())
                .orElseThrow(() -> new NotFoundException("Cabin " + r.cabinId() + " not found"));
        BigDecimal price = priceCalculator.priceStay(cabin, r.checkIn(), r.checkOut());
        return new Booking(id, r.cabinId(), r.checkIn(), r.checkOut(), r.guests(),
                r.guestName(), r.phone(), price);
    }

    private Booking find(Long id) {
        return bookings.findById(id)
                .orElseThrow(() -> new NotFoundException("Booking " + id + " not found"));
    }

    private Booking findLocked(Long id) {
        return bookings.findLockedById(id)
                .orElseThrow(() -> new NotFoundException("Booking " + id + " not found"));
    }

    static BookingResponse toResponse(Booking b) {
        return new BookingResponse(b.getId(), b.getCabinId(), b.getCheckIn(), b.getCheckOut(),
                b.getGuests(), b.getGuestName(), b.getPhone());
    }
}
