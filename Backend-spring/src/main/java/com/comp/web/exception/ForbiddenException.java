package com.comp.web.exception;

/** The caller is authenticated but may not act on this resource, such as editing someone else's problem (HTTP 403). */
public class ForbiddenException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public ForbiddenException(String message) {
        super(message);
    }
}
