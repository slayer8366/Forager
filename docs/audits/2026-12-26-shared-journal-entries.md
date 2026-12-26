# The journal's Entries into `:shared` (piece C of dispatch 2026-12-26-02): pre-build report

Dispatch: `prompts/preserved/2026-12-26-02-journal-storage-shared.md` on `records-after-173`, read whole; its rules are those
of dispatch 2026-12-03-01, "## Rules", read whole. Intent RECORD -2333, and the merge of piece A, RECORD -2334 (same branch).
The plan for the six pieces is `docs/audits/2026-12-26-shared-journal-storage.md`, sections 1 to 11, and piece A is
sections 12 to 15; I read all of it. Also read: `CLAUDE.md` (I skipped the section its own text marks as restricted),
`.claude/skills/modular-code/SKILL.md`, and the reports used as models of form, `docs/audits/2026-12-18-shared-offline-maps.md`
and `docs/audits/2026-12-26-shared-routing.md`. On the iPhone side I only read: Forager-iOS `origin/app` at 9873677, in
`Forager/work/ios-merge-retap`.

The planner's rulings for this piece, as relayed (the planner's words, not the owner's): dates through `domain/time`, and
common code sorts by `toEpochDay()`. The sort at `GetCartographyEntriesUseCase.kt:31` changes in this piece, with today's
tie order stated and pinned by a test that is green before and after. "Entries" are `CartographyEntry`. Real-database tests
are common tests that take a database from a factory, with no new test dependency in Forager's `:shared`. Planned trips
are not moved. Android's behaviour, words and stored bytes do not change. The owner's words behind the move, as the
dispatch quotes them: "First release will be a finished port, so let's keep on with the features"; "Everything except the
camera"; **"Yes, start them (Recommended)"**.

Marks used below: (read) means I opened it at the commit named; (measured) means I counted it with `wc -l`, `grep -c` or
`git grep`; (inferred) means it is my reasoning and I have not checked it.

## 1. Base and branch

`origin/pre-main` is `98b0ffb3b` (read, `git rev-parse` after `git fetch origin pre-main records-after-173`). That commit is
the merge of PR #544. Before I cut the branch, neither branch `shared-journal-entries` (local or remote) nor folder
`Forager/work/fg-journal-entries` existed (checked). Both were made with `git worktree add -b shared-journal-entries ...
origin/pre-main`. Paths below are under `app/src/main/java/com/zynergylabs/forager/app/` unless they start with `shared/`,
which means `shared/src/<set>/kotlin/com/zynergylabs/forager/app/`.

## 2. Each file that moves, and its size (measured at 98b0ffb3b)

| File | Lines | Platform dependencies (read) | How it is left behind |
|---|---|---|---|
| `domain/model/CartographyEntry.kt` (`CartographyEntry`, `FindDecision`, `TrackDecision`, `WaypointDecision`, `OfflineRegionDecision`, `PhotoAttachment`) | 155 | `java.time.LocalDate` (`:3`) | the import becomes `domain.time.LocalDate`, which is a typealias of the same class on Android |
| `domain/CartographyEntryRepository.kt` | 45 | none | moves as is |
| `domain/SaveCartographyEntryUseCase.kt` | 35 | `System::currentTimeMillis` (`:29`) | the planner's ruling: B's `systemCurrentTimeMillis` (section 3) |
| `domain/CommitCartographyEntryUseCase.kt` | 19 | `System::currentTimeMillis` (`:13`) | as above |
| `domain/CreateCartographyEntryUseCase.kt` | 25 | `LocalDate`, `UUID` (`:4-5`, `:19`), `System::currentTimeMillis` (`:18`) | `domain.time.LocalDate`, `newRecordId()` (JVM actual `UUID.randomUUID().toString()`), the clock as above |
| `domain/DeleteCartographyEntryUseCase.kt` | 8 | none | moves as is |
| `domain/GetCartographyEntryUseCase.kt` | 10 | none | moves as is |
| `domain/GetCartographyEntriesUseCase.kt` | 33 | the sort compares `LocalDate` (`:31`, needs `Comparable`) | sort by `date.toEpochDay()` (section 6) |
| `domain/GetCartographyDraftEntriesUseCase.kt` | 12 | none | moves as is |
| `domain/SetCartographyEntryShownOnMapUseCase.kt` | 13 | none | moves as is |
| `domain/GetCartographyEntryOfflineRegionUseCase.kt` | 44 | none, but it calls `isCoordinateWithinRegionTiles` (`:42`), which is in `:app` | moves as is, with the next row |
| `domain/OfflineTileMembership.kt` (`isCoordinateWithinRegionTiles`) | 43 | none: `GeoDistance.boundingBox`, `SlippyMapTile.x/y`, `LatLng`, `Region`, all already public in `:shared` (read) | **not in the plan**; moves unchanged (the planner's ruling, section 3) |
| `domain/EntryReferenceCountSource.kt` (the "Used in" counts: the interface, `NoEntryReferenceCounts`, `watchEntryReferenceCounts`, the retry delay) | 94 | none (coroutines `Flow`, `kotlin.time`, shared `ErrorLog`) | moves as is |
| `data/repository/RoomCartographyEntryRepository.kt` | 179 | `LocalDate.parse` (`:74`, `:164`), `toString()` (`:90`, `:156`) | `parseLocalDate` (JVM actual `java.time.LocalDate.parse`); `toString()` is unchanged, the same JDK call |
| `data/repository/RoomEntryReferenceCountSource.kt` | 21 | none | moves as is |

**Total:** 15 files and 736 lines. The plan counted 14 files and 693 lines, and I measured its 14 at the same 693; the
extra file is `OfflineTileMembership.kt` (43). No file holds `://` (measured, `grep -c`). No file goes past 800 lines,
and none is edited beyond the few lines named above. No `:app` main file changes except by losing these files.
`AppContainer.kt` does not change, because every constructor keeps its parameters, names and types (read, `:416`,
`:428`). No composition, Back or effect order is touched (modular-code's four questions: the files and sizes are in
the table above; nothing crosses 800; no new main file in `:app`; no order-bound code).

All 15 keep their packages, so no caller's import changes. Every declaration in them is already public.

## 3. Platform dependencies the plan did not list, and the planner's rulings on them

1. **The clock.** Save, Commit and Create default `now` to `System::currentTimeMillis`; the first report listed "none"
   for the first two. Piece B has the same need. **The planner's ruling** (relayed during this build): piece B alone adds
   `expect fun systemCurrentTimeMillis()` in new files under `shared/src/{commonMain,jvmMain,iosMain}/.../domain/time/`,
   with JVM actual `System.currentTimeMillis()`, as the first commit on `shared-journal-finds`. C does not declare its own.
   C cherry-picks that commit with its trailer unchanged, and C merges after B. **C depends on B's clock commit.** Each
   default becomes `now: () -> Long = ::systemCurrentTimeMillis`. On Android that is the same call as today, through one
   more frame.
2. **`isCoordinateWithinRegionTiles`**, at `domain/OfflineTileMembership.kt` in `:app`. **The planner's ruling:** move it
   unchanged in C as a plain rename, with a common copy of its 7 tests. **For piece D's coder:** after C,
   `isCoordinateWithinRegionTiles` is already in `:shared`. D's `GetTripReportOfflineRegionsUseCase.kt:28` calls it and
   compiles unchanged, because the package is kept.

Nothing else is needed (read): `runCatchingCancellable`, `ErrorLog`, `OfflineMapRepository`, `OfflineRegionSummary`,
`MAX_ZOOM`, `LatLng`, `Region`, `GeoDistance`, `SlippyMapTile`, the entities, `TAG_DELIMITER` and the DAO are all in
`:shared`. `NoSuchElementException` and `error(...)` are in Kotlin's common library. Unresolved names in KDoc
(`MushroomLogEntry`, `DerivedTrip`, `GalleryPhoto`, and others) are text only and do not affect the compile.

## 4. What `:shared` already has for these tables, and what the iPhone already reads from them

**`:shared` today (read):** `data/local/CartographyEntryEntity.kt`, which holds the entry, its five ref tables and
`cartography_entry_track_paths`; and `CartographyEntryDao.kt`, which has the reads (`:19-26`), `setShownOnMap` (`:104`),
the transactions `upsertEntryWithRefs` (`:113`) and `deleteEntryAndRefs` (`:136`, which also deletes the entry's track
paths), the one-shot counts (`:164-200`) and the live count flows (`:215-245`). Also there: `KeptTrackPathRepository`,
`RoomKeptTrackPathRepository`, `DeleteTrackUseCase`, and piece A's `domain/time`. No domain model, repository or use case
of entries is there yet.

**The iPhone at ios: 9873677 (read):** it reads `cartographyEntryDao()` in one place only,
`app/src/iosMain/.../journal/IosTrackActions.kt:46-53`, where `RoomKeptTrackPathRepository` sits inside the shared
`DeleteTrackUseCase`. That copies a deleted track's path into `cartography_entry_track_paths` for each entry that kept it.
`git grep -i -E 'cartography|countEntriesReferencing|EntryReferenceCount|isCoordinateWithinRegionTiles'` over its
`app/src` finds nothing else. So nothing here is moved twice, and nothing the iPhone calls changes. Forager-iOS builds
Forager's fetched `src/commonMain`, `src/jvmMain`, `src/iosMain` and `src/commonTest` (read, its
`shared/build.gradle.kts:254-281` and `forager.pin`'s notes). It supplies a real database to its own tests through
`roomBuilder(path)` (its `ForagerDatabaseTest.kt`; JVM bundled driver, iOS's libsqlite3).

## 5. Tests: which get common copies, and which stay

CI runs no `:shared` test task, so **no Android test leaves `:app`**: each stays by name, and E1 compares the same rows. The
common copies are for Forager-iOS (`jvmTest`, `iosSimulatorArm64Test`) and for local runs of `:shared:jvmTest`. JUnit's
`assert*` becomes `kotlin.test`, and backtick names become camel case. **Positions are within 0.01 of 0,0**, or on the
antimeridian and equator lines as earlier common tests did (`OfflineTileEstimateCommonTest.kt:56`). The test files I
counted were read at 98b0ffb3b.

| `:app` test (`@Test` count) | Common copy |
|---|---|
| `domain/GetCartographyEntriesUseCaseTest` 3, plus the new tie-order case (section 6) | yes: `GetCartographyEntriesUseCaseCommonTest` |
| `domain/SaveCartographyEntryUseCaseTest` 3 | yes |
| `domain/GetCartographyEntryOfflineRegionUseCaseTest` 7 | yes, with the region and points moved near 0,0 (values checked on the JVM against the `:app` function before the copy is committed) |
| `domain/OfflineTileMembershipTest` 7 | yes, with places moved as above (the "just outside" case at zoom 18, where a 1 km box is narrower than 0.01°) |
| `domain/EntryReferenceCountWatchTest` 4 | yes (`java.io.IOException` becomes the shared `map.IOException`) |
| `data/repository/EntryDeleteRefRowsTest` 2, `TrackDeleteEntryRefsTest` 12, `LiveWaypointTrackCountsTest` 4, `LiveRegionPhotoCountsTest` 4, the migration tests, every ViewModel and screen test | stay only (Robolectric, real Room) |

New in common, needing a real database (Q4's ruling): **`EntriesRoomRepositoryContract`**, an `abstract` class in
`shared/src/commonTest/.../data/repository/` with `abstract fun openDatabase(): ForagerDatabase`. In Forager it compiles
and never runs, because an abstract class is not a test class and Forager's `:shared` gets no driver. Forager-iOS runs it
by subclassing it in its own `jvmAndIosTest` with its `roomBuilder`. Its cases: a delete leaves no row in any of the five
ref tables or in `cartography_entry_track_paths`; a save replaces the ref rows wholesale and leaves no orphan; every field
reads back as written; `setShownOnMap` on a missing id fails; the live counts count committed entries and kept references
only. Common test fakes get the "Entries" prefix (`EntriesRecordingRepository`, `EntriesFakeOfflineMapRepository`).

New in `:app`: the tie-order test (section 6), one case added to `GetCartographyEntriesUseCaseTest`. It is green at the
base before any move, and green after.

## 6. The sort's tie order

Today (`GetCartographyEntriesUseCase.kt:31`, read): `sortedWith(compareByDescending { it.date }.thenByDescending {
it.updatedAtEpochMillis })`. Kotlin's `sortedWith` is stable (documented for every platform), so **two entries with the
same day and the same `updatedAtEpochMillis` keep the order `repository.getAll()` returned them in**. With Room, that order
is SQLite's for `SELECT * FROM cartography_entries WHERE isDraft = 0` (`CartographyEntryDao.kt:19`), which has no `ORDER
BY`. That makes it whatever order SQLite scans in, and it is not part of this rule (inferred). The new sort is
`compareByDescending<CartographyEntry> { it.date.toEpochDay() }.thenByDescending { it.updatedAtEpochMillis }`.
`toEpochDay()` is ISO calendar order, so this is `LocalDate.compareTo`'s order (inferred from the JDK's documented
`compareTo`, which compares year, month and day). The pin: two fully tied entries come back in the order the repository
gave them, checked both ways round (x, y gives x, y; y, x gives y, x), with the fake keeping insertion order. That case
goes in at the base first, then in the common copy.

## 7. Planted controls (one commit on `shared-journal-entries-revert`, never merged; predictions committed before they run)

- **P1, "Used in" off by one:** `RoomEntryReferenceCountSource.waypointCounts()` maps each row to `it.count + 1`.
- **P2, an entry delete that leaves a reference row:** `RoomCartographyEntryRepository.delete` deletes only the entry's
  own row (the DAO's single-row delete), not `deleteEntryAndRefs`.
- **P3, the sort's tie order reversed:** `GetCartographyEntriesUseCase` sorts `entries.reversed()`. That changes only
  fully tied entries.

Each prediction will name every red test and its message. I write them after reading each candidate test, before the
plant runs. I read each plant's reds from the JUnit XML only after the build log shows no `e:` line, and I restore the
forward change from a saved copy and check it with `sha256sum` (CLAUDE.md, Testing).

## 8. Order of commits

1. This report (pushed).
2. Tests first: the tie-order case in `:app` (green at the base); the common copies and the contract, red at
   `:shared:compileTestKotlinJvm` until the move (unresolved names).
3. B's clock commit, cherry-picked when it appears on `origin/shared-journal-finds`.
4. The renames alone (`git mv`, 15 files, packages kept, 0 insertions and 0 deletions).
5. The edits (the imports, `parseLocalDate`, `newRecordId`, the clock defaults, the sort).
6. The `$stable` lines appended to `app/compose-stability-shared.conf`: each moved class whose `$stable` reads 0 in
   `:app`'s debug classes at the base, measured with `javap`.
7. The plant on its own branch.
8. The completed report.

## 9. Collisions

- **With B (`shared-journal-finds`):** the clock, settled by the planner (section 3). No other shared source file. B's
  files (the first report's section 4.B) and these 15 do not overlap (measured: no B file is in the table above, and
  `OfflineTileMembership.kt` is named by no B file). B and C both append to `app/compose-stability-shared.conf`.
- **With routing's move 2 (`shared-routing-2`):** no file in `domain/nextturn` names any of these (inferred from the routing
  report's section 8; checked by `git grep` before the renames).

## 10. Disclosures (pre-build)

**Confirmed:** the base; that the branch and folder did not exist; every line count, import and caller cited; what the
iPhone reads at 9873677.

**Inferred:** that SQLite's order is the only source of the tie order; that `toEpochDay` order equals `compareTo` order.

**Could not determine yet:** the `$stable` of each moved class; the exact list of reds for each plant.

**Premises that were wrong or incomplete:** the plan's piece C listed 14 files, but it needs a 15th
(`OfflineTileMembership.kt`). It also gave Save and Commit "none" for platform dependencies, but both use
`System::currentTimeMillis`.

**Decided beyond scope:** none. Both additions above were ruled by the planner.

## 11. As built (the commits on `shared-journal-entries`, each pushed)

- `ef90ebf75`: this report's pre-build sections 1 to 10.
- `3724aedf5`: piece B's clock, cherry-picked from `shared-journal-finds` `cf7ece94d` with its trailer unchanged. It adds the
  three `domain/time/SystemClock*.kt` files only. **C depends on it, and C merges after B.**
- `e456b7793`: the tie-order case in `:app`'s `GetCartographyEntriesUseCaseTest`, green at the base (4 of 4, run locally
  before any move).
- `93b2aefdf`: the common tests first. `:shared:compileTestKotlinJvm` gave 294 `e:` lines, each an unresolved name still in
  `:app`, or an inference failure that follows from one.
- `a3c8321d0`: the renames alone (15 files, 0 insertions, 0 deletions).
- `d8b3c69e2`: the edits (6 files: 14 insertions, 11 deletions, plus 4 KDoc lines on the tie order).
- `ca0782506`: 5 lines appended to `app/compose-stability-shared.conf`: `NoEntryReferenceCounts`, `OfflineRegionDecision`,
  `PhotoAttachment`, `TrackDecision`, `WaypointDecision`. Measured with `javap` at the base: these five read `$stable = 0`
  (a `<clinit>` that stores nothing). `CartographyEntry`, `FindDecision`, the eight use cases and the two Room classes read
  `bipush 8` and are not listed.

**Local checks at `ca0782506`** (measured, `--no-daemon --max-workers=8`):
- `:shared:compileCommonMainKotlinMetadata`, `:shared:compileTestKotlinIosSimulatorArm64` and `IosArm64` compile.
- `:shared:jvmTest` passes 158 of 158. The 29 new common cases are among them: `GetCartographyEntriesUseCaseCommonTest` 5,
  `SaveCartographyEntryUseCaseCommonTest` 6, `GetCartographyEntryOfflineRegionUseCaseCommonTest` 7,
  `OfflineTileMembershipCommonTest` 7, `EntryReferenceCountWatchCommonTest` 4.
- `:app:assembleDebug`, `:app:assembleDebugAndroidTest` and the unit-test compile pass, with "Verified: no test-only class
  or manifest entry in app-debug.apk." and "Verified: credits/software.json covers all 194 modules ...".
- `:app:testDebugUnitTest` ran 7,871 tests: 5 failed and 24 were skipped. The 5 are the font-2.0 evening route-card and
  next-turn tests that RECORD -2334 names as failing on the rig's clock. I ran them at the base `98b0ffb3b` on the rig:
  all 5 fail there too, so they are outside this move and I did not touch them.

**The contract against a real database, once, locally, not committed:** a scratch `:app` Robolectric subclass ran
`EntriesRoomRepositoryContract`'s 9 cases over `Room.inMemoryDatabaseBuilder` (Android's SQLite under Robolectric). Its
JUnit annotations and asserts were mapped to JUnit 4. All 9 passed. The file was removed before any commit (`git status`
clean). So the contract's cases hold on one real SQLite. Forager-iOS's bundled and iOS drivers are not run here.

**`:app` bytecode** (clean `compileDebugKotlin` at the base `98b0ffb3b` and at `ca0782506`, compared class by class):
- 70 classes are gone (the moved ones and their inner classes). None was added.
- 19 classes differ. 2 are the version string (`AppUserAgent`, `AvailabilitySettingsUiKt`).
- 8 differ only in `$stable`, which the base computed at run time from moved classes that read 8 there, and now is the
  constant 8. That is the same value: `CartographyUiState`, `CartographyEntryEdits`, `CartographyEntryExits`,
  `CartographyEntryOpening`, `CartographyPendingDeletes`, `CartographyShownOnMap`, `EntriesPage$Entry`,
  `EntriesPage$PullPhoto`.
- The other 9 are composables and lambdas whose `CartographyEntry` parameter moves from "decided at run time" to
  unstable (`CartographyEntryCardKt`, `CartographyEntryEditScreenKt`, `CartographyEntryListScreenKt` and three of its
  lambdas, `CartographyEntryReportScreenKt`, `CartographyScreenKt`, `SidewaysEntryCardKt`). For the parameter, the
  comparison `CartographyEntry`'s 8 already chose at run time (`changedInstance`) is now fixed at compile time.
  **Two lambdas lose their skip path**, one `skipToGroupEnd` fewer each:
  `CartographyEntryListScreenKt$CartographyEntryListScreen$3$2$1$1$1$3$1` (the list's card slot) and one in
  `CartographyScreenKt`. That is the same kind of change the leaves move recorded for `Track` (`TrackExportList`'s
  lambda, `docs/audits/2026-12-03-shared-leaves.md` section 5), under the owner's "Accept all four (Recommended)",
  "accepting that 10 classes stay unstable (extra recomposition only, to be measured again)", RECORD -2248. The effect
  is recomposition work, not output (inferred, not checked on a phone). `CartographyEntry` cannot be listed in the
  stability file, because it was unstable (8) in `:app`.
- Stored bytes and words: unchanged by construction. The same `toString()`, `split`, `joinToString` and error texts are
  compiled from the same lines, and `parseLocalDate` is `java.time.LocalDate.parse` on Android.

## 12. Predictions (written before the head's CI run was read and before any plant ran)

**E1, head** (`workflow_dispatch` on `shared-journal-entries` at `ca0782506`). The baseline is the base's `push` run on
`pre-main` at `98b0ffb3b`. Every base row is present with the same outcome, plus exactly 1 added that passes,
`GetCartographyEntriesUseCaseTest` "two entries tied on day and modification time keep the repository's order, either way
round". The older-SDK task is unchanged. In Street, the base count plus 1. No `e:` line. Every other job is green.

**E3, head.** In the debug APK the 15 files' classes (`CartographyEntry`, `TrackDecision`, `RoomCartographyEntryRepository`,
`OfflineTileMembershipKt`, `EntryReferenceCountSourceKt` and the rest) are in the dex that holds `:shared`'s classes, beside
`GeoDistance`, with `SystemClock_jvmKt`. None stays in an `:app` dex.

**E2, the plants** (one commit on `shared-journal-entries-revert`, on top of `ca0782506`, never to merge). The reach of P3
was checked first with a probe, not a plant. A temporary `println` in `GetCartographyEntriesUseCase` reported any two
entries tied on both keys. Over the whole local `:app:testDebugUnitTest` run (7,871 tests) it fired only in
`GetCartographyEntriesUseCaseTest`'s new tie case. The probe was then removed from a saved copy, checked by `sha256sum`,
and never committed.

- **P1, "Used in" off by one:** `RoomEntryReferenceCountSource.waypointCounts()` maps each row to `it.count + 1`. In
  production only `TrackRecordingLists` reads waypoint counts, and in the tests only `LiveWaypointTrackCountsTest` and
  `EntryDeleteRefRowsTest` read them through the real source (every other test passes a fake or `NoEntryReferenceCounts`).
  Predicted red:
  - `EntryDeleteRefRowsTest` "the live counts count committed entries and kept references only, one count per id"
    ("waypoints: ... expected:<{wp-1=2}> but was:<{wp-1=3}>");
  - `LiveWaypointTrackCountsTest` "deleting the one entry that keeps a waypoint takes its count to 0, in its details and
    its delete message" ("timed out waiting for: positive control: the waypoint is listed and counted in 1 entry");
  - `LiveWaypointTrackCountsTest` "finishing an entry that keeps an already-listed waypoint takes its count to 1, in its
    details and its delete message" ("the waypoint's Used in does not count the entry just finished expected:<1> but
    was:<2>").
  The two track cases there, and every photo and region count, stay green.
- **P2, an entry delete that leaves a reference row:** `RoomCartographyEntryRepository.delete` calls
  `dao.deleteEntryById(id)` in place of `deleteEntryAndRefs`. Predicted red:
  - `EntryDeleteRefRowsTest` "deleting an entry deletes its waypoint ref rows, read from the ref table" ("the deleted
    entry's waypoint ref row outlived it expected:<[]> but was:<[wp-1]>");
  - `TrackDeleteEntryRefsTest` "deleting an entry deletes its saved paths and no other entry's" ("expected:<[entry-2]> but
    was:<[entry-1, entry-2]>").
  Every count joins `cartography_entries`, so no count test sees the orphan rows. That is why the counts' tests stay green.
- **P3, the tie order reversed:** `entries.reversed().sortedWith(...)`. Predicted red:
  - `GetCartographyEntriesUseCaseTest` "two entries tied on day and modification time keep the repository's order, either
    way round" ("x then y from the repository stays x then y expected:<[x, y]> but was:<[y, x]>").
- **Total in CI:** exactly these 6 red in `testDebugUnitTest`, and the same 6 in Street. None in the older-SDK task, and no
  `e:` line.
- **Locally, `:shared:jvmTest`:** red `GetCartographyEntriesUseCaseCommonTest.twoEntriesTiedOnDayAndModificationTimeKeep...`
  (P3) only. The other common copies use fakes, and the contract does not run here. With the scratch Robolectric subclass
  run again on the plant (local, not committed), predicted red, and only: `aDeleteLeavesNoRowOfTheEntryInAnyTable` (P2)
  and `theUsedInCountsCountCommittedEntriesAndKeptReferencesOnlyOneCountPerId` (P1, "{wp-1=3}").
  `aSaveReplacesTheRefRowsWholesaleAndLeavesNoOrphan` stays green, because a save does not go through `delete`.

  *(Corrected in the next commit, before any plant ran. Two commit hashes in section 11 were wrong when first written and
  are now `e456b7793` and `93b2aefdf`, read from `git log`. A thinking-aloud sentence in this bullet was rewritten; the
  predicted set is unchanged.)*

## 13. Evidence, against section 12

**Runs.**
- Baseline: run 51903048218, `push` on `pre-main` at `98b0ffb3b`, success. Every job is green.
- Head: run 51905233796, `workflow_dispatch` on `shared-journal-entries` at `ca0782506`. **Success on attempt 1:** build
  job 160477707287 and Street 160477707336, and the release, lint, Worker, cutter and style jobs are all green. The
  debug-only job was skipped, as it is on every branch but `pre-main` and `main`.
- Plant: run 51906061445, `shared-journal-entries-revert` at `60adb67db` (the plant commit on top of `ca0782506`).
  - Attempt 1: build job 160480335131 red as planted. Street, job 160480335127, failed **before any test ran**: Gradle
    could not download `nativeruntime-dist-compat-1.0.18.jar` ("Received status code 429 from server: Too Many
    Requests"). It had not run, so I reran the failed jobs (`gh run rerun --failed`).
  - Attempt 2: GitHub reran the build job as well. Street (job 160497776126) gave "7841 tests completed, 6 failed, 24
    skipped", and build (job 160497776346) gave "7871 tests completed, 6 failed, 24 skipped". Both list the same six
    tests, there is no `e:` line and no 429 in either log, and every other job is green.

**E1: held.** Head `testDebugUnitTest` has 7,871 rows (7,847 pass, 24 skipped), and `testDebugUnitTestOlderSdks` has 24.
Every one of the base's 7,894 rows is present with the same outcome. Exactly 1 row was added, and it passes:
`GetCartographyEntriesUseCaseTest` "two entries tied on day and modification time keep the repository's order, either way
round". I read the rows from both runs' `unit-test-report` artifacts and compared them by task, class and name. Street:
the base had 1,197 suites and 7,864 tests (0 failures, 24 skipped); the head has 1,197 suites and 7,865 tests (0
failures, 24 skipped), so +1. There is no `e:` line in the head's build or Street log. In the build job, "Verified: no
test-only class or manifest entry in app-debug.apk.", "Verified: credits/software.json covers all 194 modules ...", and
"Verified: app/schemas/ is exactly what the build exported." were printed; `:shared:compileCommonMainKotlinMetadata` and
`:app:assembleDebugAndroidTest` were green.

**E3: held** (`dexdump` on both runs' `app-debug-apk`). There are 27 dex files in both, with 46,848 classes at the base and
46,849 at the head. In the base the moved classes were in `:app`'s dex files: `CartographyEntry` and the decisions in
`classes21.dex`, the Room classes in `classes13.dex`, and the use cases, `OfflineTileMembershipKt` and
`EntryReferenceCountSourceKt` in `classes12.dex`. At the head all 71 of them are in `classes2.dex`, beside
`GeoDistance`. Added: `domain/time/SystemClock_jvmKt` (B's clock) and `CreateCartographyEntryUseCase$2` (the
`::newRecordId` reference). Removed: `CreateCartographyEntryUseCase$$ExternalSyntheticLambda0` (D8's class for the old
`{ UUID... }` lambda). `GetCartographyEntryMapDataUseCase` and `CartographyEntryMapData` stay in `classes12.dex`; they are
piece E's.

**E2: held, exactly as predicted.**
- In CI, in the plant's build job: "7871 tests completed, 6 failed, 24 skipped", with no `e:` line and no 429. Compared row
  by row with the head's run, exactly the 6 named in section 12 changed from pass to fail, each with the predicted
  message:
  - P1: `EntryDeleteRefRowsTest` live counts ("expected:<{wp-1=2}> but was:<{wp-1=3}>"), and the two
    `LiveWaypointTrackCountsTest` waypoint cases ("timed out waiting for: positive control: the waypoint is listed and
    counted in 1 entry"; "... expected:<1> but was:<2>").
  - P2: `EntryDeleteRefRowsTest` "deleting an entry deletes its waypoint ref rows ..." ("... expected:<[]> but
    was:<[wp-1]>"), and `TrackDeleteEntryRefsTest` "deleting an entry deletes its saved paths and no other entry's"
    ("expected:<[entry-2]> but was:<[entry-1, entry-2]>").
  - P3: `GetCartographyEntriesUseCaseTest`'s tie case ("x then y ... expected:<[x, y]> but was:<[y, x]>").
  - No other row changed, and the older-SDK task is unchanged.
- Locally, on the revert worktree, with no `e:` line in the build log:
  - `:shared:jvmTest`: 1 of 158 red, `GetCartographyEntriesUseCaseCommonTest.twoEntriesTiedOnDayAndModificationTime...`.
  - The scratch contract subclass, copied in for the run and then removed: exactly `aDeleteLeavesNoRowOfTheEntryInAnyTable`
    ("a child row outlived its entry") and `theUsedInCountsCountCommittedEntriesAndKeptReferencesOnlyOneCountPerId`
    ("{wp-1=3}").
  - `:app:testDebugUnitTest`: the same 6, plus the 5 rig-clock tests that also fail at the base (section 11).
- The plant lives only on `shared-journal-entries-revert`. The head's worktree was never edited by it (`git status`
  clean). `GetCartographyEntriesUseCase.kt` on the head was restored from the probe's saved copy and checked by
  `sha256sum`.

**`$stable` and Compose:** section 11.

**For Forager-iOS to pin:** commit **`ca078250661a1a554c1a1acacf3d4b7f9e882769`** (run 51905233796, green), with
`git rev-parse ca0782506:shared` = **`f599a3a7a2fe491e4c8cee007df2dd4077c13cda`**. Later commits change only `docs/`, so
the report's head has the same `shared` tree. Apart from `GpxEncoder.kt`'s, which were there before, there is no `://` in
`shared/src` at that commit (measured with `grep`).

**What the iPhone gains from this piece alone:**
- The Entries' model (`CartographyEntry` and its five decision types).
- The repository interface and its Room implementation over the shared DAO: list, drafts, get, save with refs replaced
  wholesale, delete with every child row, show on map, and the four one-shot "Used in" counts.
- The use cases: create a draft for a day (with `newRecordId` and the phone's clock), save with the stamp, commit, delete,
  reload, the Entries feed's order and the Drafts feed's order, and show or hide on map.
- The entry's offline region (`GetCartographyEntryOfflineRegionUseCase`, and `isCoordinateWithinRegionTiles`).
- The live "Used in" counts (`EntryReferenceCountSource`, `RoomEntryReferenceCountSource`, and `watchEntryReferenceCounts`
  with its retry rule).
- 29 common tests to run, and `EntriesRoomRepositoryContract` (9 cases) to subclass with its own database.
- It cannot yet show an entry's report, map or day's records. Those are pieces D and E, and the finds behind
  `FindDecision`'s ids are piece B.

**For piece D's coder:** `isCoordinateWithinRegionTiles` is already in `:shared` after C (`domain/OfflineTileMembership.kt`).
`GetTripReportOfflineRegionsUseCase` compiles unchanged against it.

## 14. Disclosures

**Confirmed (read or measured):**
- Every count, run, job, row and dex placement in sections 11 to 13.
- The base's `$stable` values.
- The contract's 9 cases on one real SQLite (Robolectric).
- That B's clock commit is identical to `cf7ece94d`.
- That the only files C shares with `shared-journal-finds` and `shared-routing-2` are `app/compose-stability-shared.conf`
  and B's three `SystemClock*.kt` (measured with `git diff --name-only` against each branch).

**Inferred, not checked:**
- That the two lost skip paths and the compile-time-unstable `CartographyEntry` parameters change recomposition work only,
  not output.
- That `toEpochDay` order is `compareTo` order for every date Android stores.
- That the iPhone's `LocalDate.toString()` writes what Android writes for these columns. Piece A's goldens cover the text,
  not these rows.

**Could not determine:** the contract's and the common tests' results on Forager-iOS's bundled and iOS drivers. They run
only after its re-pin.

**Premises that were wrong or incomplete:** the plan's piece C omitted `OfflineTileMembership.kt` and the clock (section 3;
both ruled).

**Decided beyond scope:**
- The tie-reachability probe and the scratch contract subclass: both local, both removed before any commit, both named
  above.
- Two common cases beyond the `:app` copies: `daysAcrossAMonthAndAYearBoundaryAreInCalendarOrder`, and the create and
  commit cases in `SaveCartographyEntryUseCaseCommonTest`.
- Outside this move, left as found: the 5 rig-clock tests, which fail at the base too, and one Kotlin compiler internal
  error ("Race condition detected", `JvmInlineClassLowering`, on `RouteCardTotalLineTest.kt`). It was printed during the
  first local test-compile at the base, and the build still succeeded and compiled that class.
