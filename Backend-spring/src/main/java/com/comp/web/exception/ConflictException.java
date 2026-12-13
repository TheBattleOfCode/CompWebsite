package com.comp.web.exception;

/** The request clashes with existing state, such as a username that is already taken (HTTP 409). */
public class ConflictException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public ConflictException(String message) {
        super(message);
    }
}
