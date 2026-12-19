package com.kakum.lodge.exception;

/** A 400 that names the field at fault, for rules Bean Validation cannot express alone. */
public class InvalidFieldException extends RuntimeException {

    private final String field;

    public InvalidFieldException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() { return field; }
}
