package com.kakum.lodge.repository;

import com.kakum.lodge.model.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findAllByOrderByIdAsc();

    List<Booking> findByCabinIdOrderByIdAsc(Long cabinId);

    /**
     * Bookings that overlap a stay: they start before it ends and end after it starts.
     * Call it with the new stay's check-out first, then its check-in.
     */
    List<Booking> findByCabinIdAndCheckInBeforeAndCheckOutAfterOrderByCheckInAsc(
            Long cabinId, LocalDate newCheckOut, LocalDate newCheckIn);
}
