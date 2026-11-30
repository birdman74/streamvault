package com.streamvault.backend.common;

import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.streamvault.backend.auth.exception.EmailAlreadyRegisteredException;
import com.streamvault.backend.auth.exception.GoogleAccountEmailCollisionException;
import com.streamvault.backend.auth.exception.GoogleSignInException;
import com.streamvault.backend.auth.exception.InvalidCredentialsException;
import com.streamvault.backend.library.exception.DuplicateLibraryMovieException;
import com.streamvault.backend.library.exception.DuplicateLibrarySeriesException;
import com.streamvault.backend.library.exception.InvalidWatchStatusException;
import com.streamvault.backend.library.exception.LibraryMovieNotFoundException;
import com.streamvault.backend.library.exception.LibrarySeriesNotFoundException;
import com.streamvault.backend.library.exception.RemovalNotConfirmedException;
import com.streamvault.backend.settings.exception.InvalidRatingTypeException;
import com.streamvault.backend.tmdb.exception.TmdbSeriesNotFoundException;
import com.streamvault.backend.tmdb.exception.TmdbTitleNotFoundException;
import com.streamvault.backend.tmdb.exception.TmdbUnavailableException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.put(error.getField(), error.getDefaultMessage());
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", "Validation failed");
        body.put("fields", fieldErrors);

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(EmailAlreadyRegisteredException.class)
    public ResponseEntity<Map<String, String>> handleEmailAlreadyRegistered() {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("error", "Email is already registered"));
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<Map<String, String>> handleInvalidCredentials() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", "Invalid email or password"));
    }

    @ExceptionHandler(GoogleSignInException.class)
    public ResponseEntity<Map<String, String>> handleGoogleSignIn() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", "Google sign-in failed. Please try again."));
    }

    @ExceptionHandler(GoogleAccountEmailCollisionException.class)
    public ResponseEntity<Map<String, String>> handleGoogleAccountEmailCollision() {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("error", "An account with this email already exists. Please sign in with your password."));
    }

    @ExceptionHandler(InvalidRatingTypeException.class)
    public ResponseEntity<Map<String, String>> handleInvalidRatingType(InvalidRatingTypeException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(InvalidWatchStatusException.class)
    public ResponseEntity<Map<String, String>> handleInvalidWatchStatus(InvalidWatchStatusException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(DuplicateLibraryMovieException.class)
    public ResponseEntity<Map<String, String>> handleDuplicateLibraryMovie(DuplicateLibraryMovieException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(LibraryMovieNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleLibraryMovieNotFound(LibraryMovieNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(TmdbTitleNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleTmdbTitleNotFound(TmdbTitleNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", "We could not find that movie on TMDB."));
    }

    @ExceptionHandler(DuplicateLibrarySeriesException.class)
    public ResponseEntity<Map<String, String>> handleDuplicateLibrarySeries(DuplicateLibrarySeriesException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(TmdbSeriesNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleTmdbSeriesNotFound(TmdbSeriesNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", "We could not find that series on TMDB."));
    }

    @ExceptionHandler(RemovalNotConfirmedException.class)
    public ResponseEntity<Map<String, String>> handleRemovalNotConfirmed(RemovalNotConfirmedException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(LibrarySeriesNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleLibrarySeriesNotFound(LibrarySeriesNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(TmdbUnavailableException.class)
    public ResponseEntity<Map<String, String>> handleTmdbUnavailable(TmdbUnavailableException ex) {
        log.error("TMDB upstream unavailable", ex);
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(Map.of("error",
                        "The movie database is temporarily unavailable. Please try again in a moment."));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleUnexpected(Exception ex) {
        log.error("Unhandled exception", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", "An unexpected error occurred"));
    }
}
