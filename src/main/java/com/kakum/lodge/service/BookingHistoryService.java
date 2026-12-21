package com.kakum.lodge.service;

import com.kakum.lodge.dto.BookingHistoryEntryResponse;
import com.kakum.lodge.exception.NotFoundException;
import com.kakum.lodge.model.Booking;
import com.kakum.lodge.model.BookingAction;
import com.kakum.lodge.model.BookingHistoryEntry;
import com.kakum.lodge.repository.BookingHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BookingHistoryService {

    private static final int FIRST_ENTRY = 1;

    private final BookingHistoryRepository history;

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(BookingAction action, Booking booking) {
        int nextSequence = (int) history.countByBookingId(booking.getId()) + 1;
        history.save(new BookingHistoryEntry(booking, action, nextSequence, Instant.now()));
    }

    /** A cancelled booking still has its history; only a booking that never existed is 404. */
    @Transactional(readOnly = true)
    public List<BookingHistoryEntryResponse> historyFor(Long bookingId) {
        List<BookingHistoryEntry> entries =
                history.findByBookingIdOrderBySequenceNumberAsc(bookingId);
        if (entries.isEmpty()) {
            throw new NotFoundException("Booking " + bookingId + " not found");
        }
        return entries.stream().map(BookingHistoryService::toResponse).toList();
    }

    /** The booking exactly as it was first created. */
    BookingHistoryEntry originalOf(Long bookingId) {
        return history.findByBookingIdAndSequenceNumber(bookingId, FIRST_ENTRY)
                .orElseThrow(() -> new IllegalStateException(
                        "Booking " + bookingId + " has no CREATED history entry"));
    }

    private static BookingHistoryEntryResponse toResponse(BookingHistoryEntry entry) {
        return new BookingHistoryEntryResponse(entry.getSequenceNumber(), entry.getAction(),
                entry.getRecordedAt(), BookingMapper.toDetails(entry));
    }
}
