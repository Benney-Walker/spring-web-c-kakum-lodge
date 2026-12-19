package com.kakum.lodge.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** One append-only snapshot of a booking, taken every time the booking is written. */
@Entity
@Table(name = "booking_history",
        uniqueConstraints = @UniqueConstraint(columnNames = {"booking_id", "sequence_number"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BookingHistoryEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "booking_id", nullable = false, updatable = false)
    private Long bookingId;

    @Column(name = "sequence_number", nullable = false, updatable = false)
    private int sequenceNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private BookingAction action;

    @Column(nullable = false, updatable = false)
    private Instant recordedAt;

    @Column(nullable = false, updatable = false)
    private Long cabinId;

    @Column(nullable = false, updatable = false)
    private LocalDate checkIn;

    @Column(nullable = false, updatable = false)
    private LocalDate checkOut;

    @Column(updatable = false)
    private int guests;

    @Column(nullable = false, updatable = false)
    private String guestName;

    @Column(nullable = false, updatable = false)
    private String phone;

    @Column(nullable = false, updatable = false, precision = 12, scale = 2)
    private BigDecimal totalPrice;

    public BookingHistoryEntry(Booking booking, BookingAction action, int sequenceNumber,
                               Instant recordedAt) {
        this.bookingId = booking.getId();
        this.sequenceNumber = sequenceNumber;
        this.action = action;
        this.recordedAt = recordedAt;
        this.cabinId = booking.getCabinId();
        this.checkIn = booking.getCheckIn();
        this.checkOut = booking.getCheckOut();
        this.guests = booking.getGuests();
        this.guestName = booking.getGuestName();
        this.phone = booking.getPhone();
        this.totalPrice = booking.getTotalPrice();
    }
}
