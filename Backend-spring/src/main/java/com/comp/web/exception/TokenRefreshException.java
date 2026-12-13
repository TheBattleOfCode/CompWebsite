package com.comp.web.exception;

/**
 * A refresh token was unknown, expired or already used. The token itself is never put in the message, so it
 * cannot leak into responses or logs.
 */
public class TokenRefreshException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public TokenRefreshException(String message) {
        super(message);
    }
}
