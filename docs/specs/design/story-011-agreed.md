# Agreed Design - story-011

## Summary

Test and Dev agree on the design after 1 round of review. The design is sound, the test code
conforms to the final `story-011-api-contracts.md` with no mismatches, and no PO question is
needed.

## Final API Contracts

As written in `story-011-api-contracts.md`, no amendments:

- `DELETE /api/library/movies/{id}` and `DELETE /api/library/series/{id}`, one per existing
  controller, each taking an optional `confirmed` query parameter (default `false`).
- 204 No Content on success, 400 with `{"error": "Removal requires confirmation."}` when
  unconfirmed, 404 with a type-specific fixed message when the id does not exist or belongs to
  another user, 401 unchanged.
- New `RemovalNotConfirmedException` (shared by both removal paths, mapped to 400) and
  `LibrarySeriesNotFoundException` (mirrors `LibraryMovieNotFoundException`, mapped to 404).
- `LibrarySeriesRepository.findByIdAndUserId(Long id, Long userId)` added, mirroring
  `LibraryMovieRepository`'s existing method from story-010.
- `LibraryMovieService.removeMovie` / `LibrarySeriesService.removeSeries`: check `confirmed` first
  (zero repository access if `false`), then look up by id and user id, then delete. Series
  deletion cascades to seasons/episodes via the existing entity-level cascade and `ON DELETE
  CASCADE`, no new code.
- No new DTO, no migration, no `SecurityConfig` change.

## Implementation Plan

Follow the contract's method bodies for `removeMovie` and `removeSeries` as given. Add the two new
exception classes under `com.streamvault.backend.library.exception`, each with a fixed message and
a `GlobalExceptionHandler` mapping (400 for `RemovalNotConfirmedException`, 404 for
`LibrarySeriesNotFoundException`), following the existing handler pattern in that class. Add
`findByIdAndUserId` to `LibrarySeriesRepository`. Add the two `@DeleteMapping("/{id}")` endpoints to
`LibraryMovieController` and `LibrarySeriesController`, threading `principal.userId()` exactly as
`updateStatus`/`add` already do.

## Test Coverage Confirmation

All AC-1..AC-8 criteria are covered by Test's failing tests (see `story-011-test-plan.md`'s
coverage table). Dev will add unit tests for:

- No additional lower-level concerns beyond what Test's `LibraryMovieServiceTest` /
  `LibrarySeriesServiceTest` already cover for the removal algorithm (confirmation-first ordering,
  not-found/cross-user collapsing, delete wiring). The contract's method bodies are simple enough
  that Test's Mockito-level tests already exercise every branch.

## Test Code Conformance

Checked against the final `story-011-api-contracts.md`:

| Test file | Result |
|---|---|
| `LibraryMovieServiceTest.java` | Conforms |
| `LibrarySeriesServiceTest.java` | Conforms |
| `LibraryMovieControllerTest.java` | Conforms |
| `LibrarySeriesControllerTest.java` | Conforms |
| `LibraryMovieControllerPrincipalConventionTest.java` | Conforms |
| `LibrarySeriesControllerPrincipalConventionTest.java` | Conforms |
| `LibraryMovieRepositoryTest.java` | Conforms |
| `LibrarySeriesRepositoryTest.java` | Conforms |
| `LibraryEndpointsSecurityTest.java` | Conforms |
| `LibrarySeriesEndpointsSecurityTest.java` | Conforms |
| `exception/RemovalNotConfirmedExceptionTest.java` | Conforms |
| `exception/LibrarySeriesNotFoundExceptionTest.java` | Conforms |

All test code matches the final contracts. Every constructor call (`removeMovie(userId,
libraryMovieId, confirmed)`, `removeSeries(userId, librarySeriesId, confirmed)`,
`findByIdAndUserId(id, userId)`), endpoint (`DELETE /api/library/movies/{id}`,
`DELETE /api/library/series/{id}`), query parameter (`confirmed`, default `false`), status code
(204/400/404/401), and error body (`{"error": "..."}` with the exact fixed message per exception)
in the twelve test files matches `story-011-api-contracts.md` exactly.

One cross-check worth recording: `LibrarySeriesEndpointsSecurityTest`'s cascade-gone assertion uses
`LibrarySeasonRepository.findSeasonsWithEpisodesByLibrarySeriesIdIn`, which is not part of this
story's contract but already exists in `main` from story-009 (design decision 8 there) - confirmed
by reading the current `LibrarySeasonRepository.java`. This is reuse of an existing finder, not a
new or mismatched one, consistent with Design Decision 6's claim that no new repository method is
needed to delete children.

`mvn test-compile` could not be run in this environment (offline, Maven parent POM not cached
locally), so the RED state was confirmed by manual, line-by-line review of all twelve test files
against the current production code (`LibraryMovieService`, `LibrarySeriesService`,
`LibraryMovieRepository`, `LibrarySeriesRepository`, `GlobalExceptionHandler`,
`LibraryMovieNotFoundException`) rather than a compiler run: `removeMovie`, `removeSeries`,
`findByIdAndUserId` on `LibrarySeriesRepository`, `RemovalNotConfirmedException`, and
`LibrarySeriesNotFoundException` are all absent from the current main-source tree, matching Test's
claimed RED state.
