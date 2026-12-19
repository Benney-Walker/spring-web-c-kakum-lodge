package com.kakum.lodge.service;

import com.kakum.lodge.exception.InvalidFieldException;

import java.time.LocalDate;

public final class StayDateRules {

    private static final String CHECK_OUT_FIELD = "checkOut";

    private StayDateRules() {
    }

    static void requireCheckOutAfterCheckIn(LocalDate checkIn, LocalDate checkOut) {
        if (!checkOut.isAfter(checkIn)) {
            throw new InvalidFieldException(CHECK_OUT_FIELD, "must be after checkIn");
        }
    }
}
