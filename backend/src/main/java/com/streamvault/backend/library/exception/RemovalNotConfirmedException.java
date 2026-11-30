package com.streamvault.backend.library.exception;

/**
 * Raised when a removal request against the movie or series DELETE endpoint does not carry
 * {@code confirmed=true}. Shared by both removal paths since the message and status code are
 * identical for both (AC-8). Mapped to 400 by {@code GlobalExceptionHandler}.
 */
public class RemovalNotConfirmedException extends RuntimeException {

    public RemovalNotConfirmedException() {
        super("Removal requires confirmation.");
    }
}
