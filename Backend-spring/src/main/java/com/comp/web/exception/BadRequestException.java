package com.comp.web.exception;

/** The request is well-formed but its values cannot be accepted (HTTP 400). The message is shown to the client. */
public class BadRequestException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public BadRequestException(String message) {
        super(message);
    }
}
