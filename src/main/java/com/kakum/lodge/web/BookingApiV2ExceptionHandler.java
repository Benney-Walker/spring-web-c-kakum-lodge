package com.kakum.lodge.web;

import com.kakum.lodge.dto.ApiError;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import tools.jackson.core.JacksonException;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Request-reading errors (missing header, bad JSON, wrong type) for the v2 endpoints only.
 * Scoped on purpose: v1 keeps Spring's default responses for these, exactly as before.
 */
@RestControllerAdvice(annotations = ApiV2.class)
public class BookingApiV2ExceptionHandler {

    private static final String INVALID_REQUEST = "Invalid request";
    private static final String REQUIRED = "is required";
    private static final String WRONG_FORMAT = "has the wrong format";

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ApiError> missingHeader(MissingRequestHeaderException ex) {
        return fieldError(ex.getHeaderName(), REQUIRED);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiError> missingParameter(MissingServletRequestParameterException ex) {
        return fieldError(ex.getParameterName(), REQUIRED);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> wrongType(MethodArgumentTypeMismatchException ex) {
        return fieldError(ex.getName(), WRONG_FORMAT);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> unreadableBody(HttpMessageNotReadableException ex) {
        return badFieldOf(ex)
                .map(field -> fieldError(field, WRONG_FORMAT))
                .orElseGet(() -> ApiErrors.build(HttpStatus.BAD_REQUEST,
                        "Request body is not valid JSON", Map.of()));
    }

    /** The JSON field Jackson could not read, such as checkIn for "not-a-date". */
    private static Optional<String> badFieldOf(HttpMessageNotReadableException ex) {
        if (ex.getCause() instanceof JacksonException jacksonError) {
            return jacksonError.getPath().stream()
                    .map(JacksonException.Reference::getPropertyName)
                    .filter(Objects::nonNull)
                    .reduce((outer, inner) -> inner);
        }
        return Optional.empty();
    }

    private static ResponseEntity<ApiError> fieldError(String field, String message) {
        return ApiErrors.build(HttpStatus.BAD_REQUEST, INVALID_REQUEST, Map.of(field, message));
    }
}
