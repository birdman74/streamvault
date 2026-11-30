package com.streamvault.backend.library.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Contract lives in docs/specs/design/story-011-api-contracts.md. RemovalNotConfirmedException
 * does not exist yet; this test is expected to fail to compile until Dev adds it.
 *
 * <p>Mirrors {@code LibraryMovieNotFoundExceptionTest} (story-010): pins the fixed user-facing
 * message constant that {@code GlobalExceptionHandler} echoes into the 400 body (AC-8). Shared by
 * both the movie and series removal paths, so there is exactly one of these, not one per type.
 */
class RemovalNotConfirmedExceptionTest {

    @Test
    void should_carryTheFixedUserFacingMessage_when_constructed() {
        assertThat(new RemovalNotConfirmedException().getMessage())
                .isEqualTo("Removal requires confirmation.");
    }
}
