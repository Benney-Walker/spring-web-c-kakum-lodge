package com.kakum.lodge.web;

import com.kakum.lodge.dto.ApiError;
import com.kakum.lodge.exception.BadRequestException;
import com.kakum.lodge.exception.BookingConflictException;
import com.kakum.lodge.exception.IdempotencyKeyReuseException;
import com.kakum.lodge.exception.InvalidFieldException;
import com.kakum.lodge.exception.NotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final String INVALID_REQUEST = "Invalid request";
    private static final String INTERNAL_ERROR = "Something went wrong. Please try again later.";

    // Internal failures: log the details for us, show the client nothing internal.
    @ExceptionHandler({IllegalStateException.class, DataAccessException.class})
    public ResponseEntity<ApiError> internalError(RuntimeException ex) {
        log.error("Unexpected internal error", ex);
        return ApiErrors.build(HttpStatus.INTERNAL_SERVER_ERROR, INTERNAL_ERROR, Map.of());
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ApiError> notFound(NotFoundException ex) {
        return ApiErrors.build(HttpStatus.NOT_FOUND, ex.getMessage(), Map.of());
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ApiError> badRequest(BadRequestException ex) {
        return ApiErrors.build(HttpStatus.BAD_REQUEST, ex.getMessage(), Map.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> invalid(MethodArgumentNotValidException ex) {
        Map<String, String> fields = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(f -> fields.put(f.getField(), f.getDefaultMessage()));
        return ApiErrors.build(HttpStatus.BAD_REQUEST, INVALID_REQUEST, fields);
    }

    @ExceptionHandler(InvalidFieldException.class)
    public ResponseEntity<ApiError> invalidField(InvalidFieldException ex) {
        return ApiErrors.build(HttpStatus.BAD_REQUEST, INVALID_REQUEST,
                Map.of(ex.getField(), ex.getMessage()));
    }

    @ExceptionHandler(BookingConflictException.class)
    public ResponseEntity<ApiError> conflict(BookingConflictException ex) {
        return ApiErrors.build(HttpStatus.CONFLICT, ex.getMessage(), Map.of());
    }

    @ExceptionHandler(IdempotencyKeyReuseException.class)
    public ResponseEntity<ApiError> keyReused(IdempotencyKeyReuseException ex) {
        return ApiErrors.build(HttpStatus.UNPROCESSABLE_CONTENT, ex.getMessage(),
                Map.of());
    }
}
