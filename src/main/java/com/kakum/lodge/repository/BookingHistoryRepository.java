package com.kakum.lodge.repository;

import com.kakum.lodge.model.BookingHistoryEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BookingHistoryRepository extends JpaRepository<BookingHistoryEntry, Long> {

    List<BookingHistoryEntry> findByBookingIdOrderByIdAsc(Long bookingId);

    Optional<BookingHistoryEntry> findFirstByBookingIdOrderByIdAsc(Long bookingId);

    long countByBookingId(Long bookingId);
}
