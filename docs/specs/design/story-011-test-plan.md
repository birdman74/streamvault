# Test Plan - story-011: Remove Item from Library

## Acceptance Criteria Coverage

| AC | Criterion | Test(s) |
|---|---|---|
| AC-1 | A signed-in user can remove a movie from their own library | `LibraryMovieServiceTest.should_deleteTheMovie_when_removeIsCalledWithConfirmedTrue`, `LibraryMovieControllerTest.should_return204_when_movieIsRemovedWithConfirmedTrue`, `LibraryEndpointsSecurityTest.should_return204AndDeleteTheRow_when_removeIsConfirmed` |
| AC-2 | A signed-in user can remove a series from their own library, which also removes all of that series' stored season and episode progress for that user | `LibrarySeriesServiceTest.should_deleteTheSeries_when_removeIsCalledWithConfirmedTrue`, `LibrarySeriesRepositoryTest.should_cascadeDeleteSeasonsAndEpisodes_when_theSeriesIsDeleted`, `LibrarySeriesControllerTest.should_return204_when_seriesIsRemovedWithConfirmedTrue`, `LibrarySeriesEndpointsSecurityTest.should_return204AndDeleteTheSeriesAndItsSeasonsAndEpisodes_when_removeIsConfirmed` |
| AC-3 | After removal the item no longer appears in the library list from STORY-009 for that user | `LibraryEndpointsSecurityTest.should_removeTheItemFromTheLibraryList_when_movieIsRemoved`, `LibrarySeriesEndpointsSecurityTest.should_removeTheItemFromTheLibraryList_when_seriesIsRemoved` |
| AC-4 | Removing an item deletes only that user's copy; the same TMDB title in any other user's library is untouched | `LibraryEndpointsSecurityTest.should_leaveOtherUsersCopyUntouched_when_oneUserRemovesTheirOwnMovie`, `LibrarySeriesEndpointsSecurityTest.should_leaveOtherUsersCopyUntouched_when_oneUserRemovesTheirOwnSeries` |
| AC-5 | A user can only remove items from their own library; a request against another user's item is rejected and removes nothing | `LibraryMovieServiceTest.should_throwLibraryMovieNotFoundException_when_removingAnotherUsersMovie`, `should_notDeleteAnything_when_removeTargetsAnotherUsersMovie`, `LibrarySeriesServiceTest.should_throwLibrarySeriesNotFoundException_when_removingAnotherUsersSeries`, `should_notDeleteAnything_when_removeTargetsAnotherUsersSeries`, `LibraryMovieControllerTest.should_return404WithClearMessage_when_removeTargetsAMovieNotInTheLibrary`, `LibrarySeriesControllerTest.should_return404WithClearMessage_when_removeTargetsASeriesNotInTheLibrary`, `LibraryEndpointsSecurityTest.should_return404AndDeleteNothing_when_removingAnotherUsersMovie`, `LibrarySeriesEndpointsSecurityTest.should_return404AndDeleteNothing_when_removingAnotherUsersSeries` |
| AC-6 | Removing an item that is not in the user's library returns a clear, user-facing error | `LibraryMovieServiceTest.should_throwLibraryMovieNotFoundException_when_removingAMovieThatDoesNotExist`, `LibrarySeriesServiceTest.should_throwLibrarySeriesNotFoundException_when_removingASeriesThatDoesNotExist`, `LibraryMovieNotFoundExceptionTest.should_carryTheFixedUserFacingMessage_when_constructed` (reused from story-010), `LibrarySeriesNotFoundExceptionTest.should_carryTheFixedUserFacingMessage_when_constructed`, `LibraryEndpointsSecurityTest.should_return404_when_removingANonexistentMovie`, `LibrarySeriesEndpointsSecurityTest.should_return404_when_removingANonexistentSeries` |
| AC-7 | After removing a title, a user can add the same TMDB title again as a fresh library entry with default status Planned and no prior rating, note, watch date, or source | `LibraryEndpointsSecurityTest.should_allowReAddingTheSameTmdbTitleWithDefaultPlannedStatus_when_addedAgainAfterRemovingTheMovie`, `LibrarySeriesEndpointsSecurityTest.should_allowReAddingTheSameTmdbTitle_when_addedAgainAfterRemovingTheSeries` |
| AC-8 | Removal requires an explicit confirmation step; a remove request that has not been confirmed deletes nothing | `LibraryMovieServiceTest.should_throwRemovalNotConfirmedException_when_removeIsCalledWithConfirmedFalse`, `should_notAccessRepository_when_removeIsCalledUnconfirmed`, `LibrarySeriesServiceTest.should_throwRemovalNotConfirmedException_when_removeIsCalledWithConfirmedFalse`, `should_notAccessRepository_when_removeIsCalledUnconfirmed`, `RemovalNotConfirmedExceptionTest.should_carryTheFixedUserFacingMessage_when_constructed`, `LibraryMovieControllerTest.should_return400WithClearMessage_when_removeIsNotConfirmed`, `should_defaultConfirmedToFalse_when_queryParamIsOmitted`, `LibrarySeriesControllerTest.should_return400WithClearMessage_when_removeIsNotConfirmed`, `LibraryEndpointsSecurityTest.should_return400AndDeleteNothing_when_removeIsNotConfirmed`, `LibrarySeriesEndpointsSecurityTest.should_return400AndDeleteNothing_when_removeIsNotConfirmed` |

## Cross-Story Invariants

| Invariant | Test(s) |
|---|---|
| Repository finder methods return "no match" without throwing (never an exception for an absent row), now exercised for `LibrarySeriesRepository.findByIdAndUserId` as it already is for `LibraryMovieRepository.findByIdAndUserId` (story-010) | `LibrarySeriesRepositoryTest.should_returnEmptyOptional_when_findByIdAndUserIdMatchesNoRow`, `should_returnEmptyOptional_when_findByIdAndUserIdMatchesAnIdButADifferentUser` |
| New/changed endpoints stay under `SecurityConfig`'s `anyRequest().authenticated()` rule; no new `permitAll()` entries | `LibraryEndpointsSecurityTest.should_return401_when_removeMovieIsCalledWithoutAuthentication`, `LibrarySeriesEndpointsSecurityTest.should_return401_when_removeSeriesIsCalledWithoutAuthentication` |
| The owning user id is always `principal.userId()` from the JWT, never from the request body, query string, or path trusted beyond the authorization check | `LibraryMovieControllerPrincipalConventionTest.should_threadResolvedPrincipalUserIdIntoRemoveMovie_when_removing`, `should_useADifferentPrincipalUserId_when_aDifferentUserRemovesAMovie`, `LibrarySeriesControllerPrincipalConventionTest.should_threadResolvedPrincipalUserIdIntoRemoveSeries_when_removing`, `should_useADifferentPrincipalUserId_when_aDifferentUserRemovesASeries` |
| Deleting a `LibrarySeries` aggregate root removes every cascaded `LibrarySeason` and `LibraryEpisode` row under it, and only those rows - no orphaned child rows survive, and another series' rows are untouched | `LibrarySeriesRepositoryTest.should_cascadeDeleteSeasonsAndEpisodes_when_theSeriesIsDeleted`, `should_notAffectAnotherSeriesSeasonsAndEpisodes_when_oneSeriesIsDeleted` |

Added to the persona's "Cross-Story Invariants to Always Check" list: cascade delete on
`LibrarySeries` must leave no orphaned `LibrarySeason` / `LibraryEpisode` rows. This was declared
in story-008 for inserts only; this story is the first to exercise it on delete, so it now needs
its own explicit check for any future story that touches these entities.

## API Contracts

See `story-011-api-contracts.md`.

## Design Decisions Made Explicit

See `story-011-api-contracts.md`'s own "Design Decisions Made Explicit" section (confirmation
mechanism, check ordering, 404 collapsing, 204 response, shared exception class, cascade reuse, no
new DTO, AC-7 needing no new component).

## Test Strategy

Mirrors story-007/008/009/010's layering:

- **Unit (Mockito)**: `LibraryMovieServiceTest` and `LibrarySeriesServiceTest` (removal algorithm:
  confirmation check with zero repository access when unconfirmed, not-found, cross-user, delete
  call wiring) - new methods added alongside each story's existing tests.
- **Controller slice (`@WebMvcTest`, ADR-001 Layer 1)**: `LibraryMovieControllerTest` /
  `LibrarySeriesControllerTest` (204/400/404 mapping for the new `DELETE` route) and
  `LibraryMovieControllerPrincipalConventionTest` / `LibrarySeriesControllerPrincipalConventionTest`
  (principal id threading into `removeMovie` / `removeSeries`).
- **Full-stack (`@SpringBootTest` + H2, ADR-001 Layer 2)**: new methods added to
  `LibraryEndpointsSecurityTest` and `LibrarySeriesEndpointsSecurityTest` (401 boundary, 204 +
  persistence visible via `GET /api/library`, cross-user isolation, nonexistent id, unconfirmed
  request, re-add after removal, and - series only - season/episode rows actually gone from the
  database afterward).
- **Repository (`@SpringBootTest` + H2)**: new methods added to `LibrarySeriesRepositoryTest` for
  `findByIdAndUserId` and the cascade-delete proof. `LibraryMovieRepositoryTest` gets one additional
  round-trip test proving a deleted row is gone (the finder it uses, `findByIdAndUserId`, already
  has full coverage from story-010).
- **Exception unit tests**: `RemovalNotConfirmedExceptionTest` and
  `LibrarySeriesNotFoundExceptionTest`, mirroring `LibraryMovieNotFoundExceptionTest` (story-010).

### Why the cascade-delete proof lives in `LibrarySeriesRepositoryTest`, not only end-to-end

The full-stack test proves the behavior a user can observe (the series and its progress are gone).
The repository-level test additionally proves there is no orphaned row left in `library_seasons` /
`library_episodes` even though nothing in the public API would ever let a caller query for one -
this is the same justification story-008 used for testing cascade *insert* at the repository layer
in `LibrarySeriesCascadeIdentityTest` rather than relying solely on the end-to-end add flow.

## Out of Scope

- The per-account bypass-confirmation preference (STORY-019) - no `AccountSettings` field, no
  change to the confirmation check's wiring beyond what this story defines.
- Bulk removal of multiple items in one request.
- Removing individual seasons or episodes while keeping the rest of a series.
- Undo or restore after removal.
- Any change to `POST /api/library/movies` (story-007), `POST /api/library/series` (story-008),
  `PATCH /api/library/movies/{id}/status` (story-010), or `GET /api/library` (story-009) request or
  response shapes - this story is additive only.
