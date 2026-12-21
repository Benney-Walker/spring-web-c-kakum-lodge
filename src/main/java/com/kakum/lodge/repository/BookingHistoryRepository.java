package com.kakum.lodge.repository;

import com.kakum.lodge.model.BookingHistoryEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BookingHistoryRepository extends JpaRepository<BookingHistoryEntry, Long> {

    List<BookingHistoryEntry> findByBookingIdOrderBySequenceNumberAsc(Long bookingId);

    Optional<BookingHistoryEntry> findByBookingIdAndSequenceNumber(Long bookingId,
                                                                   int sequenceNumber);

    long countByBookingId(Long bookingId);
}
