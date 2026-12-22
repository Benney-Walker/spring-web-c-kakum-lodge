package com.kakum.lodge.repository;

import com.kakum.lodge.model.Booking;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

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

    /** Bookings for the cabin that overlap the stay: they start before it ends and end after it starts. */
    @Query("""
            select b from Booking b
            where b.cabinId = :cabinId
              and b.checkIn < :checkOut
              and b.checkOut > :checkIn
            order by b.checkIn
            """)
    List<Booking> findOverlapping(@Param("cabinId") Long cabinId,
                                  @Param("checkIn") LocalDate checkIn,
                                  @Param("checkOut") LocalDate checkOut);

    /** Locks the booking row until the transaction ends, so writes to it run one at a time. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Booking> findLockedById(Long id);
}
