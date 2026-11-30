# STORY-011 Log: Remove Item from Library

> Full phase-by-phase trace of Dev/Test work on this story. STATUS.md carries only a
> one-line current status for this story; this file is the detailed record used during
> PR review. Newest entries at the top.

Spec: `docs/specs/story-011-remove-library-item.md`
Branch: `feature/story-011-remove-library-item`

---

## Phase 3: Final Verification - APPROVED on PR #33 (2026-11-30)

**Verdict: APPROVED**

Pulled `feature/story-011-remove-library-item`, ran `mvn clean verify`: 471 tests, 0 failures,
0 errors, 0 skipped; jacoco coverage checks met; `BUILD SUCCESS`.

### Diff Analysis
Dev's implementation diff (`GlobalExceptionHandler`, `LibraryMovieController`,
`LibraryMovieService`, `LibrarySeriesController`, `LibrarySeriesRepository`,
`LibrarySeriesService`, plus the two new exception classes) is additive only and matches
`story-011-api-contracts.md`'s method bodies verbatim - no existing method signature, branch, or
return shape changed.

Regression checks:
- **Schema**: no migration in the diff; no data integrity constraint touched.
- **Security config / auth**: `SecurityConfig` unchanged; both new `DELETE` routes fall under the
  pre-existing `anyRequest().authenticated()` rule. Confirmed by
  `should_return401_when_removeMovieIsCalledWithoutAuthentication` and
  `should_return401_when_removeSeriesIsCalledWithoutAuthentication` (both passing).
- **Shared repositories/services**: `LibrarySeriesRepository.findByIdAndUserId` is a new, additive
  finder - no existing finder changed. `LibraryMovieRepository.findByIdAndUserId` is reused as-is
  from story-010 with no signature change, so story-010's own callers are unaffected.
- **Cascade delete on `LibrarySeries`** (first exercise on delete rather than insert): no orphaned
  `library_seasons` / `library_episodes` rows, and another series' rows untouched, per
  `should_cascadeDeleteSeasonsAndEpisodes_when_theSeriesIsDeleted` and
  `should_notAffectAnotherSeriesSeasonsAndEpisodes_when_oneSeriesIsDeleted` (both passing).

No new regression tests were needed: the diff introduces no shared-infrastructure change beyond
what Test's Phase 1 test suite already exercises for every AC and invariant.

### AC and Invariant Coverage
All eight AC-N criteria and all four cross-story invariants from `story-011-test-plan.md` are
covered by passing tests (471/471 green) - see the Test Run Summary posted as the PR #33 verdict
comment for the full table.

### Spec Changes
None - no PO question was raised this story, no edit to `story-011-remove-library-item.md` on this
branch.

---

## Phase 2: Implementation (2026-11-30)

Implemented exactly against `story-011-agreed.md` / `story-011-api-contracts.md`, no deviation. No
additional Dev unit tests written: the agreed design's Test Coverage Confirmation found Test's
Mockito-level `LibraryMovieServiceTest`/`LibrarySeriesServiceTest` additions already exercise every
branch of the simple method bodies the contract specifies, so there was no lower-level concern left
uncovered.

New files:
- `library/exception/RemovalNotConfirmedException.java` - fixed message, shared by both removal
  paths.
- `library/exception/LibrarySeriesNotFoundException.java` - mirrors `LibraryMovieNotFoundException`.

Changed files:
- `LibrarySeriesRepository`: added `findByIdAndUserId(Long id, Long userId)`, additive, mirroring
  `LibraryMovieRepository`'s existing story-010 method.
- `LibraryMovieService` / `LibrarySeriesService`: added `removeMovie` / `removeSeries`, confirmation
  checked before any repository access, then `findByIdAndUserId` collapsing not-found/cross-user
  into one 404, then `delete(...)`. Taken verbatim from the contract's method bodies.
- `LibraryMovieController` / `LibrarySeriesController`: added `DELETE /{id}` with `confirmed`
  `@RequestParam` defaulting to `false`, threading `principal.userId()` exactly like every other
  mutating endpoint in this epic.
- `GlobalExceptionHandler`: added `RemovalNotConfirmedException` -> 400 and
  `LibrarySeriesNotFoundException` -> 404 mappings, following the existing handler pattern.

No migration, no `SecurityConfig` change, no new DTO - consistent with the contract.

Ran `mvn clean verify` in this environment (online, unlike Test's and this story's own Phase 1
review environment): full build green, all of Test's previously-RED tests across the twelve files
now pass alongside the rest of the suite, jacoco coverage checks met. No defective test found, no PO
question needed - Test's design-phase conformance check held up exactly as recorded in
`story-011-agreed.md`.

Opening PR to main next.

---

## Phase 1: Dev design review, round 1 (2026-11-30)

Agreed. Read the PO story, the test plan, the API contracts, and ran the Test Code Conformance
check against all twelve test files Test committed on this branch (`LibraryMovieServiceTest`,
`LibrarySeriesServiceTest`, `LibraryMovieControllerTest`, `LibrarySeriesControllerTest`,
`LibraryMovieControllerPrincipalConventionTest`, `LibrarySeriesControllerPrincipalConventionTest`,
`LibraryMovieRepositoryTest`, `LibrarySeriesRepositoryTest`, `LibraryEndpointsSecurityTest`,
`LibrarySeriesEndpointsSecurityTest`, `exception/RemovalNotConfirmedExceptionTest`,
`exception/LibrarySeriesNotFoundExceptionTest`). Every constructor call, method signature,
endpoint, query parameter, status code, and error body the tests use matches
`story-011-api-contracts.md` line for line - no mismatch found.

One thing worth recording from the check: `LibrarySeriesEndpointsSecurityTest`'s proof that a
series' seasons/episodes are gone after delete calls
`LibrarySeasonRepository.findSeasonsWithEpisodesByLibrarySeriesIdIn`, a method this story's
contract does not mention. Verified against the current `main`-tree `LibrarySeasonRepository.java`
that this finder already exists from story-009 (its own design decision 8) - it is reuse, not a
new or stale call, and is consistent with Design Decision 6's claim that no new repository method
is needed to delete children.

`mvn test-compile` could not run in this review environment (offline, Maven parent POM not cached
locally), so the expected RED state was confirmed by direct inspection of the current production
sources instead of a compiler run: `LibraryMovieService` has no `removeMovie`,
`LibrarySeriesService` has no `removeSeries`, `LibrarySeriesRepository` has no
`findByIdAndUserId`, and neither `RemovalNotConfirmedException` nor
`LibrarySeriesNotFoundException` exist under `com.streamvault.backend.library.exception` -
matching every symbol Test's tests call that this contract introduces.

No PO question raised - the design and the acceptance criteria are both unambiguous from Test's
own design decisions.

Committed `docs/specs/design/story-011-agreed.md`. Proceeding to Phase 2 implementation next.

---

## Phase 1: Test goes first (2026-11-30)

Complete on branch `feature/story-011-remove-library-item`, cut from `main` after STORY-010's
Phase 3 verification. Test plan (`docs/specs/design/story-011-test-plan.md`) maps every AC-1..AC-8
plus the cross-story invariants to named tests; API contracts (`docs/specs/design/story-011-api-contracts.md`)
define the first two delete endpoints in the API: `DELETE /api/library/movies/{id}` and
`DELETE /api/library/series/{id}`, one per existing controller rather than a single generic route.
No new table and no Flyway migration - both deletes rely entirely on cascade relationships
(`CascadeType.ALL`, `orphanRemoval = true`, and `ON DELETE CASCADE`) already in place from
story-008. No `SecurityConfig` change: both routes already fall under the existing
`anyRequest().authenticated()` rule.

Eight design decisions recorded as Test's implementation calls rather than spec ambiguities (see
the API contracts doc's "Design Decisions Made Explicit"): (1) AC-8's confirmation step is a
required `confirmed=true` query parameter on the DELETE request itself, not a separate network
round trip or server-side staging step - resolved by reading STORY-019's own AC-3 wording, which
reads naturally against this shape; (2) `confirmed` is checked before the repository lookup, with
zero repository access on the unconfirmed path, so an unconfirmed request against a bad id returns
400 not 404 - mirrors story-010's `updateStatus` validating input before any repository call; (3) a
request against another user's item and a request against a nonexistent item both return the
identical 404 body, continuing story-010's precedent; (4) a successful delete returns 204 No
Content, the first 204 in this API; (5) one shared `RemovalNotConfirmedException` class serves both
the movie and series removal paths, since the message and status code never differ between them;
(6) AC-2's cascade is proved by exercising the existing entity-level cascade and `ON DELETE CASCADE`
foreign keys, not by adding any new season/episode deletion logic - this story is simply the first
to call `delete()` on the `LibrarySeries` aggregate root; (7) no new DTO - `confirmed` is a plain
`@RequestParam` with a `false` default, checked in the service exactly like `status` is parsed in
story-010; (8) AC-7 (re-add after removal) requires no new component, since `addMovie`/`addSeries`
already check `existsByUserIdAndTmdbId` before writing.

**Cross-story invariant added**: cascade delete on `LibrarySeries` must leave no orphaned
`LibrarySeason` / `LibraryEpisode` row behind. This was declared in story-008 for inserts only; this
story is the first to exercise it on delete, so it is now added to the persona's "Cross-Story
Invariants to Always Check" list for any future story touching these entities.

No PO question raised this round - AC-8's "explicit confirmation step" reads unambiguously once
cross-checked against STORY-019's own spec, which already assumes confirmation is enforced at the
request/API level rather than purely in the UI.

Twelve test files touched, two new:
- `exception/RemovalNotConfirmedExceptionTest` (new, pins the fixed 400 message, shared by both
  removal paths).
- `exception/LibrarySeriesNotFoundExceptionTest` (new, mirrors `LibraryMovieNotFoundExceptionTest`
  from story-010, pins the fixed 404 message for the series path).
- `LibraryMovieServiceTest` (amended): `removeMovie` algorithm - confirmed delete calls
  `repository.delete` (AC-1), unconfirmed throws `RemovalNotConfirmedException` with zero
  repository access (AC-8), not-found and cross-user both throw `LibraryMovieNotFoundException`
  with nothing deleted (AC-5, AC-6), confirmation is checked before the not-found check (Design
  Decision 2), and the lookup is always keyed by both the path id and the principal's user id
  together.
- `LibrarySeriesServiceTest` (amended): `removeSeries` algorithm, same shape as
  `LibraryMovieServiceTest`'s additions (AC-2, AC-5, AC-6, AC-8).
- `LibraryMovieControllerTest` (amended): 204 for a confirmed remove, 400 for an unconfirmed
  remove (including the `confirmed` query param defaulting to `false` when omitted), 404 for
  `LibraryMovieNotFoundException` mapping.
- `LibrarySeriesControllerTest` (amended): same shape as `LibraryMovieControllerTest`'s additions,
  for the series route.
- `LibraryMovieControllerPrincipalConventionTest` (amended): `principal.userId()` threads into
  `removeMovie`, two different principals route to two different calls.
- `LibrarySeriesControllerPrincipalConventionTest` (amended): same shape, for `removeSeries`.
- `LibraryMovieRepositoryTest` (amended): one additional round-trip proving a deleted row is
  actually gone via `findByIdAndUserId` - the finder itself already has full coverage from
  story-010.
- `LibrarySeriesRepositoryTest` (amended): new `findByIdAndUserId` finder - empty-without-throwing
  for both a nonexistent id and another user's id (cross-story repository invariant, same pattern
  as the movie repository from story-010); plus the cascade-delete proof
  (`should_cascadeDeleteSeasonsAndEpisodes_when_theSeriesIsDeleted`,
  `should_notAffectAnotherSeriesSeasonsAndEpisodes_when_oneSeriesIsDeleted`) querying both
  `LibrarySeasonRepository.findById` and a direct JPQL episode count via `EntityManager` to prove no
  orphaned row survives, mirroring story-008's `LibrarySeriesCascadeIdentityTest` precedent for
  testing cascade behavior below the public API's visibility.
- `LibraryEndpointsSecurityTest` (amended): 401 boundary, 204 + persistence gone from `GET
  /api/library` (AC-3), cross-user isolation leaving the other user's copy untouched (AC-4), 404 for
  both cross-user and nonexistent targets (AC-5, AC-6), 400 + nothing deleted when unconfirmed
  (AC-8), and re-add after removal defaulting back to Planned (AC-7).
- `LibrarySeriesEndpointsSecurityTest` (amended): same shape as `LibraryEndpointsSecurityTest`'s
  additions, plus the season/episode-gone check via
  `LibrarySeasonRepository.findSeasonsWithEpisodesByLibrarySeriesIdIn` rather than touching the
  `LibrarySeries` entity's lazy `seasons` collection outside a transaction (this test class carries
  no `@Transactional`, unlike the repository-level test).

Expected Phase 1 RED confirmed by running `mvn test-compile`: the test module fails to compile only
on the unimplemented `RemovalNotConfirmedException`, `LibrarySeriesNotFoundException`,
`LibraryMovieService.removeMovie`, `LibrarySeriesService.removeSeries`, and
`LibrarySeriesRepository.findByIdAndUserId` symbols - no other file in the module is affected,
consistent with the story-007/008/009/010 convention.

Design iteration with Dev has not started yet - this is the Phase 1 commit. Per the workflow, at
least one Dev review round is required before implementation begins.
