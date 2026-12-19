package com.kakum.lodge.service;

import com.kakum.lodge.dto.CabinBookingRequest;
import com.kakum.lodge.exception.IdempotencyKeyReuseException;
import com.kakum.lodge.exception.InvalidFieldException;
import com.kakum.lodge.model.Booking;
import com.kakum.lodge.model.BookingHistoryEntry;
import com.kakum.lodge.model.IdempotencyKey;
import com.kakum.lodge.repository.IdempotencyKeyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Remembers which booking each Idempotency-Key created. Only successes are remembered: a
 * failed attempt created nothing, so the client may safely retry it with the same key.
 */
@Service
@RequiredArgsConstructor
public class IdempotencyService {

    public static final String HEADER = "Idempotency-Key";
    static final int MAX_KEY_LENGTH = 64;

    private final IdempotencyKeyRepository keys;
    private final BookingHistoryService history;

    public void requireValidKey(String key) {
        if (key == null || key.isBlank()) {
            throw new InvalidFieldException(HEADER, "must not be blank");
        }
        if (key.length() > MAX_KEY_LENGTH) {
            throw new InvalidFieldException(HEADER,
                    "must be at most " + MAX_KEY_LENGTH + " characters");
        }
    }

    /** The booking this key already created, as first created; 422 if the details differ. */
    public Optional<BookingHistoryEntry> findEarlierBooking(String key,
                                                            CabinBookingRequest request) {
        Optional<IdempotencyKey> found = keys.findById(key);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        BookingHistoryEntry original = history.originalOf(found.get().getBookingId());
        if (!sameDetails(original, request)) {
            throw keyReused(key);
        }
        return Optional.of(original);
    }

    public void remember(String key, Booking created) {
        try {
            keys.saveAndFlush(new IdempotencyKey(key, created.getId(), Instant.now()));
        } catch (DataIntegrityViolationException sameKeyAtTheSameMoment) {
            // Only possible when the two requests were for different cabins, so their
            // details differ: the same answer as a later reuse.
            throw keyReused(key);
        }
    }

    private static IdempotencyKeyReuseException keyReused(String key) {
        return new IdempotencyKeyReuseException(
                HEADER + " '" + key + "' was already used for a different booking request");
    }

    private static boolean sameDetails(BookingHistoryEntry original, CabinBookingRequest request) {
        return Objects.equals(original.getCabinId(), request.cabinId())
                && Objects.equals(original.getCheckIn(), request.checkIn())
                && Objects.equals(original.getCheckOut(), request.checkOut())
                && original.getGuests() == request.guests()
                && Objects.equals(original.getGuestName(), request.guestName())
                && Objects.equals(original.getPhone(), request.phone());
    }
}
