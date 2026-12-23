package com.eln.cloudplatform.exception;

/** Raised for quota violations and illegal lifecycle transitions (HTTP 409). */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
