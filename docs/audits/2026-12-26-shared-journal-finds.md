# Finds and their photos' records into `:shared`: piece B of the journal's storage (dispatch 2026-12-26-02)

Dispatch: `prompts/preserved/2026-12-26-02-journal-storage-shared.md` on `records-after-173`; its rules are dispatch
2026-12-03-01's. Intent RECORD -2333. The plan and the planner's rulings this piece builds on are in
`docs/audits/2026-12-26-shared-journal-storage.md` (sections 4.B, 6, 12 to 15); piece A (the date seam) merged into
`pre-main` as 206cb2bbd (PR #543, the owner's "Merge (Recommended)"; RECORD -2334). The planner's brief for this piece
(relayed 2026-12-26): a short pre-build section first; stop only if something needs a ruling; plants at least "a find's
delete that leaves its photo rows; a use case that returns finds of the wrong day; the sort's tie order reversed".

Marks: (read) opened at the commit named; (measured) run or counted by me; (inferred) my reasoning, not checked.

## 1. Pre-build

**Base and branch.** `origin/pre-main` is `98b0ffb3b` (read, after `git fetch`), the merge of routing's move 1 (PR #544) on top
of piece A. Branch `shared-journal-finds` cut from it in `Forager/work/fg-journal-finds`, pushed at its base.

**The files** (measured, `wc -l` at 98b0ffb3b; 32 files, 1,626 lines, the same as the plan's section 4.B; no `://` in any).
Paths under `app/src/main/java/com/zynergylabs/forager/app/`, each to the same path under
`shared/src/commonMain/kotlin/com/zynergylabs/forager/app/`, packages kept:
- `domain/model/`: `CapSection`, `HymenophoreSection`, `StipeSection`, `VeilSection`, `ContextFleshSection`,
  `HostSubstrateSection`, `SporePrintSection`, `Feature`, `Observed`, `LogPhoto`, `GalleryPhoto`, `PhotoSource`, `LogSyncState`,
  `MushroomLogEntry`;
- `domain/`: `MushroomLogRepository`, `PhotoStore`, `GetMushroomLogEntriesUseCase`, `GetDraftEntriesUseCase`,
  `CreateMushroomLogEntryUseCase`, `SaveMushroomLogEntryUseCase`, `CommitDraftEntryUseCase`, `DeleteMushroomLogEntryUseCase`,
  `StartEditingLogEntryUseCase`, `AddPhotoToGalleryUseCase`, `AddPhotoToLogEntryUseCase`, `RemovePhotoFromLogEntryUseCase`,
  `PullPhotoIntoEntryUseCase`, `UpdatePhotoLocationUseCase`, `DeleteGalleryPhotoUseCase`, `GetGalleryPhotosUseCase`,
  `FindLinkedPhotos`;
- `data/repository/RoomMushroomLogRepository.kt`.

Also touched: new files in `shared/src/{commonMain,jvmMain,iosMain}/.../domain/time/` (`Instant`, `SystemClock`), new tests,
a golden fixture under `app/src/test/resources/fixtures/`, and only my own lines appended to `app/compose-stability-shared.conf`.
No other `:app` main file is planned to change (packages kept, every moved declaration already public, the JVM types kept by
typealias); if the compiler asks for one, it is named in the as-built section.

**`Instant`, for `LogSyncState.Uploaded.uploadedAt`** (`domain/model/LogSyncState.kt:19`). It must cross, since
`MushroomLogEntry.syncState` holds it. Only the repository reads or writes it today (`RoomMushroomLogRepository.kt:208`,
`toEpochMilli()`; `:438`, `Instant.ofEpochMilli`; nothing in main code builds an `Uploaded`, read). One way meets the
brief's "the JVM side must keep `java.time.Instant` and today's stored bytes": **an `expect class Instant` whose JVM actual
is `actual typealias Instant = java.time.Instant`**, with `toEpochMilli()` and `compareTo` declared and
`instantOfEpochMilli` (JVM: `Instant.ofEpochMilli`). Measured first, before anything else: `:shared:compileKotlinJvm`,
`compileCommonMainKotlinMetadata`, `compileKotlinIosSimulatorArm64` and `compileKotlinIosArm64` all compile it (unlike
`LocalDate`, `java.time.Instant` is `Comparable<Instant>`, so the expect side may declare `Comparable`). The iPhone's class
holds epoch milliseconds, prints with the shared `IsoInstantText` and hashes with the JDK's formula. The alternatives, not
proposed: a `Long` field (changes the model's type on Android, against the brief), or keeping `LogSyncState` in `:app`
(impossible: the moved `MushroomLogEntry` holds it).

**The clock.** `CreateMushroomLogEntryUseCase.kt:46` defaults `nowEpochMillis` to `System::currentTimeMillis`. Common code
gets `expect fun systemCurrentTimeMillis(): Long` (JVM: `System.currentTimeMillis()`), in a new file of its own. Piece C needs
the same default three times (`CreateCartographyEntryUseCase.kt:18`, `SaveCartographyEntryUseCase.kt:29`,
`CommitCartographyEntryUseCase.kt:13`), so both pieces adding one would collide; reported to the planner at once, with this
proposal: B adds it in its own commit, C uses that name.

**The other platform calls** (read): `LocalDate::now` becomes `::localDateNow`, `ZoneId::systemDefault` `::systemDefaultZone`,
`Instant.ofEpochMilli(it).atZone(zone()).toLocalDate()` `localDateAt(it, zone())`, `UUID.randomUUID().toString()`
`newRecordId()` (piece A's seam; each JVM actual is the same JDK call); `LocalDate.parse` and `.toString()` in the repository
stay as they are, since on the JVM `parseLocalDate` is `LocalDate.parse` (the edit names the common function). Constructor
parameter names and types stay, so the eight `:app` tests that pass `today = { ... }` and `idGenerator = { ... }` compile
unchanged.

**The sort at `GetMushroomLogEntriesUseCase.kt:24`:** `entries.filterNot { it.isDraft }.sortedByDescending { it.foundOn }`
becomes `sortedByDescending { it.foundOn.toEpochDay() }`. **Today's tie order:** Kotlin's `sortedByDescending` is stable, so
finds of the same day keep the order `MushroomLogRepository.getAll()` gives them, which is `dao.getAllEntries()`,
`SELECT * FROM mushroom_log_entries` with no `ORDER BY` (`MushroomLogDao.kt:28`): SQLite's scan order, unspecified by SQL
(inferred: rowid order in practice). The edit keeps it because the key orders exactly as `LocalDate` does (ISO dates order
as their epoch days; piece A's goldens) and the sort is the same stable one. **Pinned by a new test, written first and green
on today's code:** a fake repository returns days and same-day finds in a fixed order, and the use case's output is asserted
whole (days newest first, same-day finds in input order, drafts left out).

**What stays on Android behind interfaces** (read): the image files and their store, `photo/FilePhotoStore.kt` (`Context`, `Uri`,
`MediaStore`, `ExifInterface`, `java.io.File`), behind `domain/PhotoStore`; the photo sources, `GalleryImportPhotoSource`
(the phone's gallery) and `CameraCapturePhotoSource` (the camera), behind `domain/model/PhotoSource`; `PhotoExporter`,
`PhotoMetadataScrub`, `PhotoOrientation`, the album and viewer UI, and every camera file. `PhotoStore` and `PhotoSource` were
already interfaces; they move, their implementations do not.

**Collision with piece C:** no file of this piece is in C's list, and none names a C type (measured with the plan's
declaration index); the shared points are `app/compose-stability-shared.conf` (append only) and the clock above. Common fakes
added here are named with a `Finds` prefix.

**Order of commits:** (1) this section; (2) the seam additions (`Instant`, `SystemClock`) and their tests; (3) tests first, at
today's code: the tie-order pin and a golden of the rows today's repository writes and the values it reads; (4) the renames
alone; (5) the edits; (6) the common tests, including the database contract that Forager-iOS runs; (7) predictions; (8) CI,
the plants on `shared-journal-finds-revert`, and the evidence.

Nothing here needs a ruling, so the build goes on.

## 2. As built

The planner agreed the clock as proposed ("piece B adds the common clock alone, in its own commit ... named
`systemCurrentTimeMillis`"): `cf7ece94d`, three new files only, sent to the planner for piece C to cherry-pick.

Commits on `shared-journal-finds`, each pushed when made:
- `febbe00b3` section 1; `cf7ece94d` the clock; `185d7a656` the common `Instant` (`InstantCommonTest`, 2, rows printed by
  `java.time.Instant`, generator beside it).
- `2ee693818` **tests first, at today's code**: `FindsRowsGoldenTest` (102 corpus finds and 4 photos through today's
  repository; the golden `app/src/test/resources/fixtures/finds-rows-golden/rows.txt`, 212 lines, every column of every row
  written and every value read back) and `GetMushroomLogEntriesTieOrderTest` (2). Both green there.
- `a86294e38` **the renames alone**: 32 files, `git diff --stat -M` 0 insertions, 0 deletions, all R100.
- `cd245afc2` **the edits** (7 moved files and `app/compose-stability-shared.conf`, 38 lines appended). No `:app` main file
  changed (`git diff --stat 2ee693818 cd245afc2 -- app/src/main`: only the renames out). The rows golden is unchanged by
  the move (measured: `FindsRowsGoldenTest` green after the edits).
- `c3c86ccc5` the common tests: `FindsPhotoUseCasesCommonTest` 14, `FindsListOrderCommonTest` 3, `FindsRepositoryCommonTest`
  6 (over `FindsInMemoryMushroomLogDao`, which runs the shared DAO's own transactions), and **`FindsRoomDatabaseContract`
  (5, abstract: the tests that need a real database; they run in Forager-iOS once it subclasses the contract with its
  driver and re-pins)**. A local-only copy of the contract ran against Robolectric's in-memory Room: 5 of 5 (not
  committed).
- `51a1bb3dc` `FindsDatabaseRowsTest` (5): the contract's cases in `:app` on Robolectric's Room, so CI runs them. **Why:**
  while predicting the first plant I found that no `:app` test reads the photo references a find's delete leaves
  behind (`RoomMushroomLogRepositoryTest`'s delete case reads only `getAll()` and the gallery's rows, which orphaned
  references do not change); without it, that plant would turn nothing red in CI.

**`$stable` (measured).** Clean `:app:compileDebugKotlin` at the base (`2ee693818`) and at the edits, with Compose reports
switched on by two local-only lines in `app/build.gradle.kts` (removed before every commit; `git diff` of that file empty):
- The moved files declared 56 classes with a `$stable` field in `:app`: **38 read 0** (37 with no initialiser,
  `GalleryPhoto` from `LogPhoto.$stable`), **18 read 8** (`MushroomLogEntry`, `HymenophoreSection`, `StipeSection`,
  `SporePrintSection`, `SporePrint`, `LogSyncState.Uploaded`, 11 use cases and `RoomMushroomLogRepository`). The 38 are
  the lines appended; `Feature.Present` and `Observed.Recorded` as `<_>` (stable when their type argument is).
- `:app` classes: 123 left `:app` (all declared in the 32 files), none new, **34 differ in bytecode**. 2 by the version
  string only (`AppUserAgent`, `AvailabilitySettingsUiKt`, as in every earlier move). 12 compute `$stable` at compile time
  instead of reading a moved class's at run time, to the same value (evaluated: base expression against the moved
  classes' measured values, head constant). **One `:app` class changes value: `ui/map/MapBubbles.kt`'s
  `MapBubbleContent.Photo`, 0 to 8.** Its report reads `Runtime(LogPhoto)` at the base and `Uncertain(List)` at the head:
  with `LogPhoto` now known stable, the compiler judges its other field, `keptIn: List<JournalEntryOnMap>`, which at the
  base it had folded into `LogPhoto`'s run-time check. The remaining 19 are composables and their lambdas.
- Compose's metrics: skippable composables 1,007 to **1,004**; known-stable arguments 19,090 to 19,100, known-unstable 135
  to 147, run-time 1,079 to 1,057. The composables report: 12 parameters go from "decided at run time" to stable
  (`LogPhoto`, `GalleryPhoto`, as at run time before) or to unstable (`MushroomLogEntry`, `$stable` 8 before, so unstable
  then too). **The three that lose their skip path** (one `skipToGroupEnd` fewer each, read with `javap`): the row-content
  lambdas `{ entry -> FindTileWithOptions(...) }` at `ui/log/FindsGalleryScreen.kt:210` and `:216` (Drafts and Log), and the
  find row lambda at `ui/log/RecordsLogbookList.kt:158`. Their `entry: MushroomLogEntry` was compared by instance before
  (`changedInstance`, since its run-time `$stable` was 8); now the lambda body runs whenever its parent recomposes (the
  tile inside it still skips). Nothing they draw changes; how often their code runs does. **This needs the planner's,
  or the owner's, word before merge** (section 4, Q1).

**Local checks:** `:shared` JVM, metadata, both iOS klibs and test klibs compile; `:shared:jvmTest` green; the touched
`:app` area (121 tests, then `FindsDatabaseRowsTest`) green; "Verified: no test-only class or manifest entry in
app-debug.apk.", "Verified: credits/software.json covers all 194 modules ..."; `:app:assembleDebugAndroidTest` green.

## 3. Predictions (written before the head's CI run and before any plant runs)

**E1, head.** Baseline: the `push` run on `pre-main` at 98b0ffb3b (run 51903048218, to be read when done). Head: every base
row present with the same outcome, plus exactly 8 added, all pass: `FindsRowsGoldenTest` 1,
`GetMushroomLogEntriesTieOrderTest` 2, `FindsDatabaseRowsTest` 5. Older-SDK task unchanged. Street: its base plus 8. No
`e:` line.

**E3, head.** In the debug APK every class declared in the 32 files is in the dex holding `:shared`'s classes (beside
`GeoDistance`) and in no `:app` dex; new there too: `Instant_jvmKt`, `SystemClock_jvmKt`; nothing else leaves `:app`.

**E2, the plants,** each its own commit on `shared-journal-finds-revert`, run together in one CI run:
- **P1, a find's delete that leaves its photo rows:** `RoomMushroomLogRepository.delete` calls `dao.deleteEntryById(id)` in
  place of `dao.deleteEntryAndCrossRefs(id)`. Red: `FindsDatabaseRowsTest.aFindsDeleteLeavesNoneOfItsPhotoRows` (the
  cross-references read `[(f1, p1), (f1, p2), (f2, p2)]` for `[(f2, p2)]`); locally also
  `FindsRepositoryCommonTest.aFindsDeleteLeavesNoneOfItsPhotoRowsAndKeepsAnothersFindsRows`. Green:
  `RoomMushroomLogRepositoryTest` (its delete case reads `getAll()` and the gallery rows, which the orphans do not change)
  and `FindPhotosOffMapTest`'s "a deleted find's photos come back as standalone photos ..." (a photo is hidden only by a
  committed find that exists, `FindLinkedPhotos.isHidden`).
- **P2, finds of the wrong day:** `RoomMushroomLogRepository.getForDay` reads `dao.getAllEntries()` in place of
  `dao.getEntriesForDay(foundOnKey)`. Red: `FindsDatabaseRowsTest.theFindsOfADayAreThatDaysOnly` (`[before, on-1, after]`
  for `[on-1]`), `GetDerivedTripUseCaseTest` "a find at 11-59pm local belongs to that evening's trip, not the next day's"
  (the next day claims `evening-find`); locally `FindsRepositoryCommonTest.theFindsOfADayAreThatDaysOnly`. Green:
  `GetCartographyEntryMapDataUseCaseTest` (it keeps finds by the entry's kept ids, so extra finds draw nothing), and
  `GetDerivedTripUseCaseTest`'s other cases (one find or none in the database).
- **P3, the tie order reversed:** `GetMushroomLogEntriesUseCase` sorts `entries.filterNot { it.isDraft }.asReversed()`. Red:
  `GetMushroomLogEntriesTieOrderTest`'s two cases; locally `FindsListOrderCommonTest`'s first two (its drafts case stays
  green). I read the order assertions of the other ten `:app` classes that build this use case: each lists one find, or
  finds of different days, or compares as a set; so no other red is predicted, and any is a miss to be named.
- **Totals in CI:** 4 red in `testDebugUnitTest` and the same 4 in Street; none in the older-SDK task; no `e:` line.
- **Not observable here:** `FindsRoomDatabaseContract` would go red on P1 and P2 in Forager-iOS (its `aFindsDelete...` and
  `theFindsOfADay...`); shown here only through its `:app` copy.

## 4. Questions

- **Q1 (before merge):** the Compose differences of section 2: `MapBubbleContent.Photo` now unstable (0 to 8), and three
  find-row lambdas without their skip path. Options: (a) accept, as the owner accepted the leaves piece's ten unstable
  classes and its one lost skip path ("Accept all four (Recommended)", RECORD -2248; the planner's reading that it applies
  here is not mine to make); (b) list `MapBubbleContent.Photo` in the configuration (an `:app` class, outside the file's
  stated purpose); (c) leave `LogPhoto` out of the configuration (then `MapBubbleContent.Photo` stays 8 anyway and the
  photo parameters become unstable too: worse). No option restores the three skip paths without listing
  `MushroomLogEntry` as stable, which it was not in `:app` (its `$stable` read 8), so that is not proposed.

## 5. Evidence, against section 3

**Runs.**
- Baseline: run 51903048218, `push` on `pre-main` at 98b0ffb3b, success.
- Head: run 51906098765, `workflow_dispatch` on `shared-journal-finds` at `e10b31555`, **success on attempt 1**, every job
  (no 429 or `e:` line in the build or Street log).
- Plants: run 51906124255, `shared-journal-finds-revert` at `efb530e79` (P1 `1e7c9a0e8`, P2 `184fae7fd`, P3 `efb530e79`, on
  `e10b31555`). Build (job 160480536406) and Street (160480536218) red as planted; release, lint, Worker, cutter and style
  checkers green; no 429 or `e:` line in either red job's log.

**E1: held.** Head `testDebugUnitTest` 7,878 rows (7,854 pass, 24 skipped): every one of the base's 7,870 rows present with
the same outcome, exactly the 8 predicted added, all pass; `testDebugUnitTestOlderSdks` 24 unchanged (both runs'
`unit-test-report` artifacts, row by row). Street: base 7,864 tests over both tasks, head 7,872 (+8), 0 failures. Verifiers
in the head's build job: "Verified: no test-only class or manifest entry in app-debug.apk.", "Verified:
credits/software.json covers all 194 modules ...", "Verified: app/schemas/ is exactly what the build exported."; the
metadata and androidTest steps green.

**E3: held** (`dexdump` on both runs' `app-debug-apk`). 27 dex files in both; 46,848 classes to 46,850. 127 classes changed
dex, all to `classes2.dex` (where `GeoDistance` is), from `classes12`, `classes13` and `classes21`: their 55 top-level names
are all declared in the 32 files, and all 32 files are covered. Added only `Instant_jvmKt` and `SystemClock_jvmKt`; none
removed.

**E2: held in the reds that matter, with two misses in my prediction.** 6 red in `testDebugUnitTest` ("7878 tests
completed, 6 failed, 24 skipped") and the same 6 in Street ("7848 tests completed, 6 failed, 24 skipped"); none in the
older-SDK task; every other row as at the head (compared row by row):
- P1: `FindsDatabaseRowsTest.aFindsDeleteLeavesNoneOfItsPhotoRows` ("expected:<[(f2, p2)]> but was:<[(f1, p1), (f1, p2), (f2,
  p2)]>"), as predicted. `RoomMushroomLogRepositoryTest` and `FindPhotosOffMapTest` stayed green, as predicted.
- P2: `FindsDatabaseRowsTest.theFindsOfADayAreThatDaysOnly` ("expected:<[on-1]> but was:<[before, on-1, after]>") and
  `GetDerivedTripUseCaseTest` "a find at 11-59pm local ..." ("the next day's trip must not also claim this find"), as
  predicted; **and, not predicted, `DayScopedIndexMigrationTest` "pre-existing rows in all four indexed tables survive the 9
  to 10 migration, and the new day-scoped queries find them"**: its line 112 asks `getForDay("2026-08-06")` to be empty and
  gets the migrated find of 2026-08-05. A red P2 does cause; I had not looked in the migration tests for `getForDay`.
- P3: `GetMushroomLogEntriesTieOrderTest`'s two cases ("expected:<[z, y, x]> but was:<[x, y, z]>"; the long case with each
  day's finds reversed), as predicted; no other red.
- **Miscount:** section 3 says "4 red in `testDebugUnitTest`", but its own list names 5 (1 + 2 + 2); with the miss, 6.
- Locally `:shared:jvmTest` on the revert worktree (no `e:` line): exactly the 4 predicted common reds
  (`FindsRepositoryCommonTest` delete and day cases, `FindsListOrderCommonTest`'s first two; messages naming the planted
  rows). The plants live only on `shared-journal-finds-revert`; the head's worktree was never edited by them.

**For Forager-iOS to pin (after the planner's word on Q1):** commit **`e10b3155581a915b01f1cfb4d87de2214b37e26f`** (run
51906098765, green), `git rev-parse e10b31555:shared` = **`1db7d697d993b0ebdcd8c6f6eda8301aad9469b7`**. Later commits change
only `docs/`. No `://` in `shared/src` beyond `GpxEncoder.kt`'s. **Its gate gains:** a subclass of
`data/repository/FindsRoomDatabaseContract` (5 tests: a find's delete, a draft commit, a gallery photo's delete, one day's
finds, a round trip) with a fresh database per test; and the new common tests run as before (`InstantCommonTest` 2,
`FindsPhotoUseCasesCommonTest` 14, `FindsListOrderCommonTest` 3, `FindsRepositoryCommonTest` 6).

**Not done here, owed elsewhere:** the iOS results of every common test and of the contract; Q1 of section 4.
