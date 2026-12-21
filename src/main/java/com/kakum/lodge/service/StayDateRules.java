package com.kakum.lodge.service;

import com.kakum.lodge.exception.InvalidFieldException;

import java.time.LocalDate;

public final class StayDateRules {

    private static final String CHECK_OUT_FIELD = "checkOut";
    private static final String CHECK_IN_FIELD = "checkIn";
    private static final String REQUIRED = "is required";

    private StayDateRules() {}

    public static void requireCheckOutAfterCheckIn(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null) {
            throw new InvalidFieldException(CHECK_IN_FIELD, REQUIRED);
        }
        if (checkOut == null) {
            throw new InvalidFieldException(CHECK_OUT_FIELD, REQUIRED);
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new InvalidFieldException(CHECK_OUT_FIELD, "must be after checkIn");
        }
    }
}
