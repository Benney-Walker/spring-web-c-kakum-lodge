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
import java.util.stream.IntStream;

@Service
@RequiredArgsConstructor
public class BookingHistoryService {

    private final BookingHistoryRepository history;


    // Must join the caller's transaction, so a booking and its history entry are saved together.
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(BookingAction action, Booking booking) {
        history.save(new BookingHistoryEntry(booking, action, Instant.now()));
    }

    /** A cancelled booking still has its history; only a booking that never existed is 404. */
    @Transactional(readOnly = true)
    public List<BookingHistoryEntryResponse> historyFor(Long bookingId) {
        List<BookingHistoryEntry> entries = history.findByBookingIdOrderByIdAsc(bookingId);
        if (entries.isEmpty()) {
            throw new NotFoundException("Booking " + bookingId + " not found");
        }
        // The sequence is the entry's position: ids only grow, so id order is write order.
        return IntStream.range(0, entries.size())
                .mapToObj(index -> toResponse(index + 1, entries.get(index)))
                .toList();
    }

    /** The booking exactly as it was first created. */
    BookingHistoryEntry originalOf(Long bookingId) {
        return history.findFirstByBookingIdOrderByIdAsc(bookingId)
                .orElseThrow(() -> new IllegalStateException(
                        "Booking " + bookingId + " has no CREATED history entry"));
    }

    private static BookingHistoryEntryResponse toResponse(int sequence, BookingHistoryEntry entry) {
        return new BookingHistoryEntryResponse(sequence, entry.getAction(),
                entry.getRecordedAt(), BookingMapper.toDetails(entry));
    }
}
