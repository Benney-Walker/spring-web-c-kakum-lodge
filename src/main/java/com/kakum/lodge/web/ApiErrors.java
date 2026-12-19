package com.kakum.lodge.web;

import com.kakum.lodge.dto.ApiError;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.Instant;
import java.util.Map;

/** Builds every error body in one shape, so all handlers stay consistent. */
public final class ApiErrors {

    private ApiErrors() {
    }

    static ResponseEntity<ApiError> build(HttpStatus status, String message,
                                          Map<String, String> fields) {
        return ResponseEntity.status(status)
                .body(new ApiError(Instant.now(), status.value(), status.getReasonPhrase(),
                        message, fields));
    }
}
