package com.kakum.lodge.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(
        name = "bookings",
        indexes = @Index(name = "idx_bookings_cabin_dates",
        columnList = "cabin_id, check_in, check_out")
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // A plain column, not a foreign key: v1 lets the front desk delete a cabin that has
    // bookings, and a foreign key would turn that into an error.
    @Column(nullable = false)
    private Long cabinId;

    @Column(nullable = false)
    private LocalDate checkIn;

    @Column(nullable = false)
    private LocalDate checkOut;

    private int guests;

    @Column(nullable = false)
    private String guestName;

    @Column(nullable = false)
    private String phone;

    // Fixed when the booking is made, so a later rate change never alters an agreed stay.
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalPrice;
}
