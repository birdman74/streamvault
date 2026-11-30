# API Contracts - story-011: Remove Item from Library

## Overview

Adds the first delete paths over the library: `DELETE /api/library/movies/{id}` and
`DELETE /api/library/series/{id}`. Kept as two endpoints, one per existing controller, mirroring
the add/update split already in place (`LibraryMovieController` / `LibrarySeriesController`) rather
than a single generic `/api/library/{id}` route - there is no shared table to delete from, and
`LibraryItemType` is not threaded into either controller today.

Neither route is added to `SecurityConfig`'s `permitAll()` set, so both fall under the existing
`anyRequest().authenticated()` rule exactly like every other `/api/library/**` route - no
`SecurityConfig` change.

## Endpoint: DELETE /api/library/movies/{id}

Removes one movie from the authenticated user's own library. Covers AC-1, AC-3, AC-4, AC-5, AC-6,
AC-7, AC-8.

`{id}` is `library_movies.id`, the same id used by `PATCH /api/library/movies/{id}/status`
(story-010).

### Request

No body. One query parameter:

| Field | Type | Rules |
|---|---|---|
| confirmed | boolean query param | Optional, defaults to `false`. Must be `true` for the delete to proceed (AC-8). |

Example: `DELETE /api/library/movies/42?confirmed=true`

### Response - 204 No Content

The row (and, for a race with a concurrent read, nothing else - a movie has no child rows) is
gone. No body.

### Response - 400 Bad Request (not confirmed)

`confirmed` was omitted or `false`. Nothing is read or written on this path.

```json
{
  "error": "Removal requires confirmation."
}
```

### Response - 401 Unauthorized

No JWT / invalid JWT. Reuses the existing `SecurityConfig` authentication entry point, unchanged
by this story.

### Response - 404 Not Found

Either the id does not exist at all, or it belongs to a different user. Both cases return the
identical body, matching story-010's precedent for this same collapsing choice:

```json
{
  "error": "This movie is not in your library."
}
```

Nothing is written in this path.

## Endpoint: DELETE /api/library/series/{id}

Removes one series, and every season/episode row under it, from the authenticated user's own
library. Covers AC-2, AC-3, AC-4, AC-5, AC-6, AC-7, AC-8.

`{id}` is `library_series.id`, the same id returned as `LibrarySeriesResponse.id` from
`POST /api/library/series` (story-008) and as `LibraryItemResponse.id` for `type == "SERIES"` from
`GET /api/library` (story-009).

### Request

Same shape as the movie endpoint: no body, one optional `confirmed` query parameter, default
`false`.

Example: `DELETE /api/library/series/7?confirmed=true`

### Response - 204 No Content

The series row, every `library_seasons` row under it, and every `library_episodes` row under
those seasons are gone (AC-2). This relies on the cascade relationships already declared in
`LibrarySeries.seasons` and `LibrarySeason.episodes` (`CascadeType.ALL`, `orphanRemoval = true`,
story-008) and backed by `ON DELETE CASCADE` on both child tables' foreign keys
(`V6__create_library_series_tables.sql`) - no new cascade configuration, no new migration. This
story is the first to exercise that cascade on delete; every prior story only exercised it on
insert.

### Response - 400 Bad Request (not confirmed)

Same shape as the movie endpoint:

```json
{
  "error": "Removal requires confirmation."
}
```

### Response - 401 Unauthorized

Same as the movie endpoint.

### Response - 404 Not Found

Either the id does not exist at all, or it belongs to a different user:

```json
{
  "error": "This series is not in your library."
}
```

Nothing is written in this path.

## New Components (contract for Dev to implement against)

These do not exist yet, or are extended from their current shape. Tests in this branch are written
against these names and will fail to compile until Dev implements them - the expected RED state,
consistent with prior stories' contracts.

### `com.streamvault.backend.library.exception.RemovalNotConfirmedException` (new)

Shared by both the movie and series removal paths - one exception, one message, one
`GlobalExceptionHandler` mapping:

```java
public class RemovalNotConfirmedException extends RuntimeException {
    public RemovalNotConfirmedException() {
        super("Removal requires confirmation.");
    }
}
```

Mapped to 400.

### `com.streamvault.backend.library.exception.LibrarySeriesNotFoundException` (new)

Mirrors `LibraryMovieNotFoundException` (story-010) exactly, for the series path:

```java
public class LibrarySeriesNotFoundException extends RuntimeException {
    public LibrarySeriesNotFoundException() {
        super("This series is not in your library.");
    }
}
```

Mapped to 404.

### `com.streamvault.backend.library.LibrarySeriesRepository` (extended)

New finder, additive, no change to any existing method:

```java
Optional<LibrarySeries> findByIdAndUserId(Long id, Long userId);
```

Returns `Optional.empty()` for both "no row with that id" and "row exists but belongs to a
different user" - never throws. Same cross-story invariant `LibraryMovieRepository.findByIdAndUserId`
already satisfies (story-010).

`LibraryMovieRepository` needs no change: `findByIdAndUserId(Long id, Long userId)` already exists
from story-010 and is reused as-is for the movie removal path.

### `com.streamvault.backend.library.LibraryMovieService` (extended)

New method, added alongside `addMovie` and `updateStatus`:

```java
public void removeMovie(Long userId, Long libraryMovieId, boolean confirmed) {
    if (!confirmed) {
        throw new RemovalNotConfirmedException();
    }

    LibraryMovie movie = libraryMovieRepository.findByIdAndUserId(libraryMovieId, userId)
            .orElseThrow(LibraryMovieNotFoundException::new);

    libraryMovieRepository.delete(movie);
}
```

Order of operations, matching `updateStatus`'s existing "validate the input before touching the
repository" style:

1. `confirmed` must be `true` - throws `RemovalNotConfirmedException` with **no**
   `LibraryMovieRepository` access on this path (AC-8). This runs before the ownership check, so an
   unconfirmed request against a nonexistent or another user's row still returns 400, not 404 (see
   Design Decision 2 below).
2. `findByIdAndUserId(libraryMovieId, userId)` - empty means either "no such row" or "someone
   else's row"; both throw `LibraryMovieNotFoundException` (AC-5, AC-6).
3. `delete(movie)`.

### `com.streamvault.backend.library.LibrarySeriesService` (extended)

New method, added alongside `addSeries`:

```java
public void removeSeries(Long userId, Long librarySeriesId, boolean confirmed) {
    if (!confirmed) {
        throw new RemovalNotConfirmedException();
    }

    LibrarySeries series = librarySeriesRepository.findByIdAndUserId(librarySeriesId, userId)
            .orElseThrow(LibrarySeriesNotFoundException::new);

    librarySeriesRepository.delete(series);
}
```

Same order of operations as `removeMovie`. `delete(series)` cascades to every `LibrarySeason` and
`LibraryEpisode` under it (AC-2) via the existing entity-level cascade; no season or episode
repository call is needed here.

### `com.streamvault.backend.library.LibraryMovieController` (extended)

New endpoint, added alongside `add` and `updateStatus`:

```java
@DeleteMapping("/{id}")
public ResponseEntity<Void> remove(
        @AuthenticationPrincipal AuthenticatedUser principal,
        @PathVariable Long id,
        @RequestParam(name = "confirmed", defaultValue = "false") boolean confirmed) {
    libraryMovieService.removeMovie(principal.userId(), id, confirmed);
    return ResponseEntity.noContent().build();
}
```

### `com.streamvault.backend.library.LibrarySeriesController` (extended)

New endpoint, added alongside `add`:

```java
@DeleteMapping("/{id}")
public ResponseEntity<Void> remove(
        @AuthenticationPrincipal AuthenticatedUser principal,
        @PathVariable Long id,
        @RequestParam(name = "confirmed", defaultValue = "false") boolean confirmed) {
    librarySeriesService.removeSeries(principal.userId(), id, confirmed);
    return ResponseEntity.noContent().build();
}
```

The owning user id is always `principal.userId()` resolved from the JWT on both endpoints, matching
every other mutating endpoint in this epic - there is no `userId` anywhere in the request for a
client to override.

### `com.streamvault.backend.common.GlobalExceptionHandler` (extended)

Two new handlers:

```java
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
```

### Database migration

None. No schema change. The cascade delete behavior this story relies on (AC-2) was already
declared in `V6__create_library_series_tables.sql` (`ON DELETE CASCADE`) and in
`LibrarySeries`/`LibrarySeason`'s `@OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)`
mappings, both from story-008.

## Design Decisions Made Explicit

Test's own implementation calls, not spec ambiguities, recorded here for Dev and Brian's
visibility (same discipline as story-010):

1. **The AC-8 confirmation step is implemented as a required `confirmed=true` query parameter on
   the DELETE request itself, not as a separate network round trip or a stateful "staging" step.**
   The story's own notes say the *presentation* of the confirmation (dialog, typed confirmation,
   second click) is a UI decision; this contract only needs a mechanism that makes "a remove
   request that has not been confirmed deletes nothing" true at the API boundary. A single request
   carrying an explicit flag satisfies that literally and needs no server-side state between a
   "propose" and a "commit" call. STORY-019's own AC-3 wording - "a remove request ... completes
   without a separate confirmation step" when the bypass preference is on - reads naturally against
   this shape: today the client must always send `confirmed=true` itself after showing its own
   dialog; STORY-019 will let the client (or, if that story's design puts the check server-side,
   the backend) skip requiring that explicit flag for users who opted out of the prompt. That
   wiring is entirely STORY-019's to design - this contract does not anticipate it further.
2. **`confirmed` is checked before the repository lookup, with zero repository access on the
   unconfirmed path.** Mirrors story-010's `updateStatus` validating the status value before any
   `LibraryMovieRepository` call. One consequence: an unconfirmed request against an id that does
   not exist, or belongs to another user, returns 400 ("Removal requires confirmation"), not 404.
   AC-8 requires only that an unconfirmed request "deletes nothing," which this still satisfies; AC-5
   and AC-6 are about requests that *are* confirmed but still invalid for another reason. A request
   that is both unconfirmed and against a bad id is "deletes nothing" either way, and this ordering
   keeps one validation rule (confirmation) fully independent of a database round trip, exactly as
   status parsing is in story-010.
3. **A request against another user's item and a request against a nonexistent item both return
   404 with the same message**, continuing story-010's precedent (itself continuing the
   `LibraryMovieRepository`/`LibrarySeriesRepository` no-unscoped-finder pattern from story-007/008)
   of never letting a response distinguish "no such row" from "someone else's row."
4. **Response code for a successful delete is 204 No Content, with no body.** This is the first
   delete endpoint in the API; 204 is the standard REST response for a delete that leaves nothing
   to return, and there is no existing precedent in this codebase to instead reuse (no other
   endpoint returns 204 today, but none has had reason to).
5. **One exception class, `RemovalNotConfirmedException`, is shared by both the movie and series
   removal paths**, rather than two separate classes. The message and status code are identical for
   both; splitting it in two would duplicate a class with no behavioral difference. This differs
   from `LibraryMovieNotFoundException` / `LibrarySeriesNotFoundException`, which must stay separate
   because their messages differ ("movie" vs "series").
6. **AC-2's cascade is proved by exercising the existing entity-level cascade (`CascadeType.ALL`,
   `orphanRemoval = true`) and the existing `ON DELETE CASCADE` foreign keys, not by adding any new
   season/episode deletion logic.** Both were already in place from story-008 for the insert path;
   this story is simply the first to call `delete()` on the aggregate root. No new
   `LibrarySeasonRepository` or `LibraryEpisodeRepository` method is needed to delete children -
   only to prove in a test that they are gone afterward.
7. **No new DTO.** Unlike `UpdateMovieStatusRequest` (story-010), there is no JSON body to validate,
   so there is nothing for Bean Validation to attach to. The `confirmed` flag is a plain
   `@RequestParam` with a `false` default, checked in the service exactly like `status` is parsed in
   the service rather than left to Bean Validation when the error needs service-level context.
8. **AC-7 (re-add after removal) requires no new component.** `addMovie` / `addSeries` already
   check `existsByUserIdAndTmdbId` before writing (story-007/008); once the row is deleted that
   check is `false` again, so a re-add proceeds through the existing add path unchanged, defaulting
   to `WatchStatus.PLANNED` exactly as a first-time add does. This contract adds only a test proving
   that end to end, not any new code path.

## Out of Scope for this contract

- The per-account bypass-confirmation preference (STORY-019) - this contract defines the step that
  story turns on/off, not the preference itself.
- Bulk removal of multiple items in one request.
- Removing individual seasons or episodes while keeping the rest of a series.
- Undo or restore after removal.
- Any change to `POST /api/library/movies`, `POST /api/library/series`,
  `PATCH /api/library/movies/{id}/status`, or `GET /api/library`'s request/response shapes - this
  story is additive only.
