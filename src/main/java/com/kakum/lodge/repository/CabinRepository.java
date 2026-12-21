package com.kakum.lodge.repository;

import com.kakum.lodge.model.Cabin;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CabinRepository extends JpaRepository<Cabin, Long> {

    List<Cabin> findAllByOrderByIdAsc();

    /** Locks the cabin row until the transaction ends, so bookings for it run one at a time. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Cabin> findLockedById(Long id);
}
