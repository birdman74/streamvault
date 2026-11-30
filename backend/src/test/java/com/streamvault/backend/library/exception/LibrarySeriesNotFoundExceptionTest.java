package com.streamvault.backend.library.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Contract lives in docs/specs/design/story-011-api-contracts.md. LibrarySeriesNotFoundException
 * does not exist yet; this test is expected to fail to compile until Dev adds it.
 *
 * <p>Mirrors {@code LibraryMovieNotFoundExceptionTest} (story-010): pins the fixed user-facing
 * message constant that {@code GlobalExceptionHandler} echoes into the 404 body (AC-5, AC-6).
 */
class LibrarySeriesNotFoundExceptionTest {

    @Test
    void should_carryTheFixedUserFacingMessage_when_constructed() {
        assertThat(new LibrarySeriesNotFoundException().getMessage())
                .isEqualTo("This series is not in your library.");
    }
}
