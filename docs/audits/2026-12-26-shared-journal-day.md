# The day's records, for a new entry, into `:shared` (piece D of dispatch 2026-12-26-02)

Dispatch: `prompts/preserved/2026-12-26-02-journal-storage-shared.md` (read whole, on `records-after-173`'s worktree); its
rules are dispatch 2026-12-03-01's. The plan and the planner's rulings are in
`docs/audits/2026-12-26-shared-journal-storage.md` (section 4.D, sections 5 to 7, and section 12 on dates); the method
followed is pieces B and C's (`2026-12-26-shared-journal-finds.md`, `2026-12-26-shared-journal-entries.md`). Also read:
`CLAUDE.md` (I skipped the section its own text marks as restricted) and `.claude/skills/modular-code/SKILL.md`. The owner's
words behind the move, as the dispatch quotes them: "First release will be a finished port, so let's keep on with the
features"; "Everything except the camera"; **"Yes, start them (Recommended)"**. The planner's brief for this piece (the
planner's words, not the owner's): move the seven files "with no change to Android's behaviour, words or stored bytes".

Marks: (read) opened at the commit named; (measured) run or counted by me; (inferred) my reasoning, not checked.

## 1. Base, branch, and what was checked before anything moved

`origin/pre-main` is `cfd768478` (read, after `git fetch`): the merge of piece C (PR #546), on top of pieces A and B. Branch
`shared-journal-day` and folder `Forager/work/fg-journal-day` did not exist; both made with `git worktree add -b
shared-journal-day ... origin/pre-main`, and the branch pushed at its base.

**The seven files** (measured, `wc -l` at cfd768478: 516 lines, the plan's count). Paths under
`app/src/main/java/com/zynergylabs/forager/app/`, each to the same path under
`shared/src/commonMain/kotlin/com/zynergylabs/forager/app/`, packages kept:

| File | Lines | What it needed (read) | How it is met |
|---|---|---|---|
| `domain/LocalDayRange.kt` | 68 | `java.time.LocalDate`, `ZoneId`, `ZoneId.systemDefault()`, `date.atStartOfDay(zone).toInstant().toEpochMilli()` (`:3-4`, `:57-59`) | piece A's `domain.time`: `LocalDate` and `ZoneId` (typealiases of the same classes on Android), `systemDefaultZone()`, `startOfDayEpochMillis(zone)`, whose JVM actuals are those same JDK calls (`LocalDate.jvm.kt:23`, `:27`) |
| `domain/OfflineRegionDayIndex.kt` (and `OfflineRegionMetadata`) | 54 | `Region` | already in `:shared`; unchanged |
| `data/repository/RoomOfflineRegionDayIndex.kt` | 35 | `OfflineRegionDao`, `OfflineRegionEntity`, `runCatchingCancellable` | all in `:shared`; unchanged |
| `domain/GetDerivedTripUseCase.kt` | 59 | `LocalDate`, `ZoneId`, `ZoneId.systemDefault()` (`:4-5`, `:38`); the finds', tracks' and waypoints' repositories | `domain.time`; the repositories are in `:shared` (pieces B and earlier) |
| `domain/model/DerivedTrip.kt` | 25 | `LocalDate`; `MushroomLogEntry`, `Track`, `Waypoint` | `domain.time`; the models are in `:shared` |
| `domain/GetTripReportOfflineRegionsUseCase.kt` | 37 | `OfflineMapRepository`, `isCoordinateWithinRegionTiles` | in `:shared` (the second since piece C); unchanged |
| `domain/EntryContents.kt` | 238 | `LocalDate` (`:7`, passed through at `:116`); `CartographyEntry`, `ComputeTrackStatisticsUseCase`, `WaypointDesignation` | `domain.time`; the rest in `:shared` |

Nothing contradicted the plan or the rulings: every type compiles in common code, no platform call beyond the plan's list,
no file of piece E or F was needed, and no `:app` main file changed except by losing these seven (`git diff --name-only
cfd768478 HEAD` outside `shared/` and `app/src/test`: only `app/compose-stability-shared.conf`). `AppContainer.kt` is
unchanged: every constructor keeps its parameters. No file is over 238 lines; no composition, Back or effect order is touched
(modular-code's four questions). No `://` in any moved or new file (measured).

**A fact found by asking who calls it, for the iPhone's planner.** `DerivedTrip.offlineRegions`, the list that
`OfflineRegionDayIndex` and `RoomOfflineRegionDayIndex` produce ("regions downloaded on this day"), has **no reader in
`:app`'s main code** (measured: `git grep -E '\.offlineRegions\b' -- app/src/main shared/src/commonMain`; the two
`trip.offlineRegions` in `ui/log/CartographyEntryOpening.kt:71` and `:140` are the private `TripReportCandidates`' field, which
holds `GetTripReportOfflineRegionsUseCase`'s result, "regions whose tiles cover the day"). The editor's offline maps come from
the second use case only. The day index moves as the dispatch lists it, is read on every new entry, and its result is shown
nowhere on Android.

## 2. As built (commits on `shared-journal-day`, each pushed when made)

- `2d760923b` **the renames alone**: seven files, `git mv`, 0 insertions, 0 deletions.
- `6d232978d` **the edits**: four files, 20 insertions, 10 deletions. The imports become `domain.time`'s; the two default
  zones become `systemDefaultZone()`; `LocalDayRange.of`'s two bounds become `date.startOfDayEpochMillis(zone)` and
  `date.plusDays(1).startOfDayEpochMillis(zone)`; eight KDoc lines on `LocalDayRange` say so. `foundOnKey` is still
  `date.toString()`. The other three files are byte for byte the base's.
- `d810ae7cc` **four lines appended to `app/compose-stability-shared.conf`** (section 3).
- `41199a801` **tests** (section 4). This is the commit CI ran and the one to pin.

**No seam was added.** Everything this piece needed was in piece A's `domain.time` already.

**Stored bytes and words.** These files write nothing: they read. The one text they form is the finds' day key,
`date.toString()`, unchanged and the JDK's on Android. The millisecond bounds are the same JDK calls, reached through one more
function. No user-facing word is in any of the seven files.

## 3. `$stable` and `:app`'s bytecode (measured)

Clean `:app:compileDebugKotlin` at the base (`cfd768478`) and at the head, classes compared file by file, and the Compose
compiler's reports written outside the tree by a Gradle init script (nothing in the repository was edited for it).

**The moved classes at the base** (`javap -p -c` on `:app`'s debug classes): 30 class files left `:app`, all declared in the
seven files; none was added. 13 of them carry a `$stable` field:
- **read 0** (a `<clinit>` that stores nothing): `EntryContents`, `EntryIncludedCounts`, `EntryWaypointItem`,
  `EntryOfflineMapItem`, `GetDerivedTripUseCase`, `OfflineRegionMetadata`;
- **read 8** (`bipush 8`): `EntryTrackItem`, `EntryFindItem`, `EntryTrackWithWaypoints`, `LocalDayRange`, `DerivedTrip`,
  `GetTripReportOfflineRegionsUseCase`, `RoomOfflineRegionDayIndex`.

**What was appended, and what was not.** Four lines: `EntryContents`, `EntryIncludedCounts`, `GetDerivedTripUseCase`,
`OfflineRegionMetadata`. **`EntryWaypointItem` and `EntryOfflineMapItem` also read 0 and are not listed**, because listing
them changed `:app` further from the base, not nearer (measured, three configurations):

| Configuration | `:app` class files that differ from the base (beyond the two that hold the version string) | What differs |
|---|---|---|
| no line added | `CartographyEntryEditScreenKt`, `CartographyEntryReportScreenKt`, `CartographyScreenKt`, `EntryContentsPanelKt` | as the next row, and `EntryContentsPanel`'s `contents` parameter is compared with `changedInstance` where the base's run-time check chose `changed` |
| **the four lines (committed)** | the same four | only what is listed under "the four files" below |
| all six that read 0 | the same four | as the row above, and **three row lambdas in `EntryContentsPanel` (`{ setIncluded(waypoint, it) }` twice, and the offline map's) are remembered with `changed` (equals) where the base used `changedInstance` (identity)** |

So a line in this file does more than restore a run-time `$stable` of 0: it also makes every remembered lambda that captures
the class compare it by `equals`, which the base did not do for a class whose stability it read at run time. For these two
classes nothing in `:app` needs the line (their rows are passed to `ItemRow(item: EntryItem)`, which gets no stability bit
for them at the head with or without the line), so they are left out. **This is a choice for the planner to confirm**: the
file's header says a class that read 0 is listed; two that read 0 are not, for the measured reason above. Whether pieces B
and C's lines had the same effect on lambdas was not looked at here.

**The four files that differ, with the four lines** (base against head, `javap -c`, jump targets normalised):
- `EntryContentsPanelKt`: the `contents: EntryContents` parameter was compared with `changed` or `changedInstance` by a bit
  its caller passed (`EntryContents.$stable`, 0, so `changed`); now `changed`, fixed at compile time. The five `ItemRow` calls
  no longer pass their item's `$stable` (`EntryTrackItem`, `EntryWaypointItem` twice, `EntryFindItem`,
  `EntryOfflineMapItem`).
- `CartographyEntryEditScreenKt` and `CartographyEntryReportScreenKt`: the `candidates: DerivedTrip?` parameter was compared
  by the same run-time choice (`DerivedTrip.$stable`, 8, so `changedInstance`); now `changedInstance`, fixed. One `remember`
  key on it in each loses its run-time guard and calls `changed` as the guard did when the bit was set. The edit screen no
  longer passes `EntryContents.$stable` (0) to the panel.
- `CartographyScreenKt`: no longer passes `DerivedTrip.$stable` to those two screens.
- Counts in those four files, base/head: `skipToGroupEnd` 14/14, 15/15, 14/14, 4/4, so **no skip path is lost**;
  `changedInstance` 31/31, 26/26, 55/55, 21/20; `Composer.changed` 49/48, 58/57, 92/92, 20/20.

**The Compose reports, base against head.** Composables: three parameter lines differ and nothing else: `candidates:
DerivedTrip?` (twice) from decided-at-run-time to `unstable`, and `contents: EntryContents` to `stable`, each the value it
had at run time. Module metrics: skippable composables 1,002 and 1,002; restartable 1,432 and 1,432; known-stable arguments
19,103 to 19,104, known-unstable 157 to 164, decided-at-run-time 1,044 to 1,036; classes with inferred stability 974 to 961
(the 13 that left).

**One effect that remains, which no line in the file can hold; the owner's to accept.** At the base an `ItemRow` given a
track's or a find's item was told by its caller that the item was unstable (`EntryTrackItem.$stable` and
`EntryFindItem.$stable`, both 8) and compared it by identity. At the head the caller passes no bit for a class from
`:shared`, so `ItemRow` compares those two kinds of item with `equals`. Read from the bytecode, the row's decision to redraw
is still the same in every case: the same row is also given `{ setIncluded(item, it) }`, a lambda remembered on the item's
identity in both builds, so a new but equal item still gives the row a new lambda and the row still redraws; an identical
item skips in both. (inferred from reading the bytecode; not run on a phone, and no test can see a recomposition count.) The
waypoint's and the offline map's rows were compared with `equals` at the base (their `$stable` was 0) and still are.

## 4. Tests

CI runs no `:shared` test task, so no Android test left `:app`: `LocalDayRangeTest` 6, `GetDerivedTripUseCaseTest` 6,
`GetTripReportOfflineRegionsUseCaseTest` 5 and `EntryContentsTest` 7 stay by name and are untouched.

**New in `:app`, so CI runs them** (both classes run green at the base `cfd768478` first, in a base worktree, 4 of 4 and 8
of 8; and green at the head):
- `data/repository/DayRecordsDatabaseTest` (4, Robolectric's Room): a record at the last moment before a day, at its first
  moment, at its last moment and at the next midnight, for offline maps, waypoints and finds; every stored field of a
  region read back; a track across midnight in both days and no other. **Why:** before it, nothing in `:app` read
  `RoomOfflineRegionDayIndex` for a region of another day (`GetDerivedTripUseCaseTest` has one region, on its own day), so a
  day index that returned every region would have turned nothing red.
- `domain/GetDerivedTripUseCaseReadsTest` (8, fakes): all four reads are asked for the same day (8 March 2026 in Los
  Angeles, 23 hours long), what they return is passed on whole with drafts, and each failed read fails the day. **Why:**
  against a real database no read can be made to fail, and the range each read was given cannot be seen. Its expected
  bounds are `java.time`'s, worked out in the test and not through `LocalDayRange`.

**New in `shared/src/commonTest`** (for Forager-iOS's `jvmTest` and `iosSimulatorArm64Test`; here `:shared:jvmTest`):
`LocalDayRangeCommonTest` 7 (every expected millisecond printed by `java.time`, JDK 21.0.13.1, tzdata 2026f, for Los
Angeles, UTC and Kolkata), `GetTripReportOfflineRegionsUseCaseCommonTest` 7, `EntryContentsCommonTest` 9,
`GetDerivedTripUseCaseCommonTest` 8, and **`DayRecordsRoomContract` (4, abstract: Forager-iOS subclasses it with a fresh
database per test; it runs nowhere in this repository)**. Fakes are named with a `Day` prefix. Positions are within 0.01 of
0,0, or on the equator at the antimeridian for "far away"; the "just outside" cases ask at zoom 18, where a 1 km area's box
is wider than a tile and the case can fail.

## 5. Predictions (committed before the head's CI run was read and before any plant ran)

**E1, head** (run 51925369011, `workflow_dispatch` on `shared-journal-day` at `41199a801`). Baseline: the `push` run on
`pre-main` at `cfd768478`, run 51922414254 (in progress as this is written). Every base row present with the same outcome,
plus exactly 12 added, all pass: `DayRecordsDatabaseTest` 4 and `GetDerivedTripUseCaseReadsTest` 8. The older-SDK task
unchanged. Street: its base count plus 12. No `e:` line. Every other job green.

**E3, head.** In the debug APK every class declared in the seven files is in the dex that holds `:shared`'s classes (beside
`GeoDistance`) and in no `:app` dex; nothing else leaves `:app`. Whether D8 adds or drops a synthetic class is not
predicted; any is named.

**E2, the plants**: five commits on `shared-journal-day-revert`, on top of `41199a801`, never to merge, run together in one
CI run. For each I read every test that reaches the planted line (the searches are named), so a red outside these lists is
a miss to be named.

- **P1, a day that is always 24 hours:** `LocalDayRange.of` sets `startOfNextDay = startOfDay + 86_400_000L`. It changes a
  range only on a day that is not 24 hours long in the zone asked. Tests that pass a zone to the moved code: `LocalDayRangeTest`,
  `GetDerivedTripUseCaseTest`, and the two new classes (`git grep 'ZoneId.of('` over `app/src/test`; the other hits do not
  call it). Red:
  - `LocalDayRangeTest` "a spring-forward DST transition day spans 23 hours, not a naive 24" ("expected:<PT23H> but
    was:<PT24H>");
  - `LocalDayRangeTest` "a fall-back DST transition day spans 25 hours, not a naive 24" ("expected:<PT25H> but was:<PT24H>");
  - `GetDerivedTripUseCaseReadsTest` "all four reads are asked for the same local day, a 23-hour one" (the three ranges
    read `1772956800000..1773043200000` for `1772956800000..1773039600000`);
  - `GetDerivedTripUseCaseReadsTest` "a failed tracks read fails the day, it is not an empty list" (its second assertion,
    the same range).
  Green: `GetDerivedTripUseCaseTest`'s DST waypoint case (00:05 is inside both the 23-hour and the 24-hour range, and the
  day before is an ordinary day); `DayRecordsDatabaseTest` (5 August). **In CI the default zone is taken to be UTC** (the
  workflow sets none), so "with no zone given the day is the phone's own" stays green there; **on the rig, whose zone is
  America/Los_Angeles, it goes red too** (8 March is 23 hours there).
- **P2, every region asked at one zoom:** `GetTripReportOfflineRegionsUseCase` asks at
  `OfflineMapRepository.MAX_ZOOM.toInt()` (15) in place of `region.maxZoom.toInt()`. Every other region that reaches this
  use case in a test has `maxZoom = 15.0` or the list is empty (read: `NetworkFixExclusionPerConsumerTest.kt:287`,
  `JournalPendingDeleteTest.kt:1504-1505`; the stub repositories of the eight other classes that build it each list no
  region). Not traced: a test that builds the whole `AppContainer` and opens an entry's editor over regions of another zoom;
  none is known. Red:
  - `GetTripReportOfflineRegionsUseCaseTest` "each region is tested at its own maxZoom, and a coarser maxZoom is at least
    as inclusive" (expected the coarse region, was `[]`).
- **P3, a day index that returns every region:** `RoomOfflineRegionDayIndex` reads `dao.getAll()`. No main code reads its
  result (section 1), so only a test that reads a derived trip's `offlineRegions` can see it. Red:
  - `DayRecordsDatabaseTest` "the offline maps of a day are those downloaded in it, first moment in, next midnight out"
    ("expected:<[2, 3]> but was:<[1, 2, 3, 4]>");
  - `DayRecordsDatabaseTest` "a day's records are that day's only, draft finds included" ("expected:<[2]> but was:<[1, 2,
    4]>").
  Green: `GetDerivedTripUseCaseTest`'s region case and `DayRecordsDatabaseTest`'s field case (one region, on its day).
- **P4, a failed waypoints read becomes an empty list:** `GetDerivedTripUseCase` reads the waypoints with `.getOrElse {
  emptyList() }`. No other test makes a day read fail (`git grep` for a failing `getForDay` in `app/src/test`: four hits,
  each `error("not used")` in a fake of another use case). Red:
  - `GetDerivedTripUseCaseReadsTest` "a failed waypoints read fails the day" ("expected same:<java.lang.IllegalStateException:
    waypoints> was not:<null>").
- **P5, a walk's Start and End counted as waypoints:** `EntryContents.included` counts every included waypoint item,
  without `it.designation == null`. The panel's summary line is read in `EntryDataScreensTest` only (`git grep
  ENTRY_SUMMARY_LINE_TAG`). Red:
  - `EntryContentsTest` "the included counts leave out a track's own Start and End" (`waypoints=2` expected, `waypoints=4`);
  - `EntryContentsTest` "left-out items are not counted, and the group says some or all are left out" (`waypoints=0`
    expected, `waypoints=2`);
  - `EntryContentsTest` "new items are listed at the top only, each in the group whose switch settles it" ("a new item is
    not counted as included expected:<2> but was:<4>");
  - `EntryDataScreensTest` "the panel opens on its summary, with its groups closed and the owner's words" (the line reads
    "In this entry: 1 track, 4 waypoints, 1 find");
  - `EntryDataScreensTest` "touches across an item's switch change that item only" (at its first touch: "1 track, 3
    waypoints, 1 find" for "1 track, 1 waypoint, 1 find");
  - `EntryDataScreensTest` "an item new since the last save is flagged at the top, and Include settles it" ("1 track, 4
    waypoints, 1 find").
  Green: `EntryContentsTest` "with no candidates loaded ..." (4 either way); `EntryDataScreensTest` "touches across a group's
  switch ..." (with the track's group left out, only the loose waypoint is included: "1 waypoint, 1 find" either way);
  `EntryLabelsTest` (it gives the line its counts directly).
- **Totals in CI:** 4 + 1 + 2 + 1 + 6 = **14 red in `testDebugUnitTest`**, the same 14 in Street, none in the older-SDK task,
  no `e:` line.
- **Locally, `:shared:jvmTest` on the revert worktree, 10 red:** P1 `LocalDayRangeCommonTest.aSpringForwardDayIs23HoursLong`
  and `aFallBackDayIs25HoursLong`, `GetDerivedTripUseCaseCommonTest.allFourReadsAreAskedForTheSameLocalDay` and
  `aFailedTracksReadFailsTheDayNotAnEmptyList`; P2 `GetTripReportOfflineRegionsUseCaseCommonTest.eachRegionIsAskedAtItsOwnTopZoom`
  and `aPointJustOutsideASmallRegionsTilesIsLeftOutNotTriviallyKept` (at zoom 15 that point shares a tile with the area); P3
  none (the contract does not run here); P4 `GetDerivedTripUseCaseCommonTest.aFailedWaypointsReadFailsTheDay`; P5
  `EntryContentsCommonTest`'s three (`theIncludedCounts...`, `leftOutItems...`, `newItems...`).
- **Not observable here:** `DayRecordsRoomContract` on P3 in Forager-iOS (its first and third cases); shown here only
  through its `:app` twin.

## 6. Evidence, against section 5

**Runs.**
- Baseline: run 51922414254, `push` on `pre-main` at `cfd768478`, success, every job green.
- Head: run 51925369011, `workflow_dispatch` on `shared-journal-day` at `41199a801`. **Success on attempt 1**: build job
  160542021672 and Street 160542021687, and the release, lint, Worker, cutter and style jobs, all green (the debug-only job
  is skipped on every branch but `pre-main` and `main`). No `e:` line and no "Too Many Requests" in the build or Street log.
- Plants: run 51925751776, `shared-journal-day-revert` at `2a620747d` (P1 `9569d85f8`, P2 `777603abc`, P3 `c5156a0e2`, P4
  `645e97840`, P5 `2a620747d`, on `41199a801`).
  - Attempt 1: build job 160543231317 red as planted ("7891 tests completed, 14 failed, 24 skipped"; no `e:` line, no
    "Too Many Requests"). Street, job 160543231542, **failed before any test ran**: "Could not resolve all files for
    configuration ':app:debugUnitTestRuntimeClasspath'", with "Too Many Requests" from the artifact server, for both test
    tasks. Not run, so not a result; the failed jobs were rerun (`gh run rerun --failed`, the first of at most two).
  - Attempt 2 (GitHub reran the build job as well): Street, job 160553510968, ran: "7861 tests completed, 14 failed, 24
    skipped", and its totals step "1202 suites: {'tests': 7885, 'failures': 14, 'errors': 0, 'skipped': 24}". Build, job
    160553510688: "7891 tests completed, 14 failed, 24 skipped". Both list the same 14 tests as attempt 1's build job; no
    `e:` line and no "Too Many Requests" in either log; every other job green. One rerun was enough.

**E1: held.** Head `testDebugUnitTest` has 7,891 rows (7,867 pass, 24 skipped) and `testDebugUnitTestOlderSdks` 24. Every
one of the base's 7,879 rows (7,855 pass, 24 skipped) and 24 older-SDK rows is present with the same outcome; exactly 12
rows were added, all pass: `DayRecordsDatabaseTest`'s 4 and `GetDerivedTripUseCaseReadsTest`'s 8. Read from both runs'
`unit-test-report` artifacts and compared by task, class and name. Street: base 1,200 suites and 7,873 tests (0 failures, 24
skipped), head 1,202 suites and 7,885 tests (0 failures, 24 skipped): +12. In the head's build job: "Verified: no test-only
class or manifest entry in app-debug.apk.", "Verified: credits/software.json covers all 194 modules on
releaseRuntimeClasspath, and reproduces all 2 NOTICE files they carry.", "Verified: app/schemas/ is exactly what the build
exported."; `:shared:compileCommonMainKotlinMetadata` and `:app:assembleDebugAndroidTest` ran and the job is green.

**E3: held** (`dexdump` on both runs' `app-debug-apk`). 27 dex files and 46,850 classes in both; none added, none removed.
Exactly 30 classes changed dex file, all to `classes2.dex`, where `GeoDistance` is: 26 from `classes12.dex` (the use cases,
`EntryContents` and its items, `LocalDayRange`, `OfflineRegionDayIndex`, `OfflineRegionMetadata`), 3 from `classes13.dex`
(`RoomOfflineRegionDayIndex` and its two), 1 from `classes21.dex` (`DerivedTrip`). They are the 30 class files that left
`:app`'s compile output (section 3). No other class changed dex file.

**E2: held in CI's build job, exactly as predicted.** Compared row by row with the head's run: 14 rows went from pass to
fail, the 14 named in section 5, each with the predicted message, and no other row changed; the older-SDK task is unchanged.
- P1: `LocalDayRangeTest` ("expected:<PT23H> but was:<PT24H>"; "expected:<PT25H> but was:<PT24H>"); `GetDerivedTripUseCaseReadsTest`
  "all four reads ..." and "a failed tracks read ..." (each `1772956800000..1773043200000` for `...1773039600000`). "with no
  zone given ..." stayed green in CI, as predicted for a UTC runner.
- P2: `GetTripReportOfflineRegionsUseCaseTest` "each region is tested at its own maxZoom ..." (expected the region with
  `maxZoom=2.0`, was `[]`).
- P3: `DayRecordsDatabaseTest` ("expected:<[2, 3]> but was:<[1, 2, 3, 4]>"; "expected:<[2]> but was:<[1, 2, 4]>").
- P4: `GetDerivedTripUseCaseReadsTest` "a failed waypoints read fails the day" ("expected same:<java.lang.IllegalStateException:
  waypoints> was not:<null>").
- P5: `EntryContentsTest`'s three (`waypoints=4` for 2; `waypoints=2` for 0; "expected:<2> but was:<4>"); `EntryDataScreensTest`'s
  three (the summary line read "1 track, 4 waypoints, 1 find", "1 track, 3 waypoints, 1 find", "1 track, 4 waypoints, 1 find").
- Street (attempt 2): the same 14 and no other, against the head's 0 of 7,885.
- **So three of the five plants were caught only by this piece's two new classes** (P3 and P4 wholly, P1 in part): at the
  base, a day index returning every region and a swallowed failed read would each have turned no test red.

**The plants locally, on the revert worktree** (no `e:` line in the build log; the head's worktree was never edited by a
plant, `git status` clean there):
- `:shared:jvmTest`: "214 tests completed, 10 failed", exactly the 10 predicted, each with its own message
  (`LocalDayRangeCommonTest` "the end is 9 March's own midnight, not 8 March's plus 24 hours expected:<1773039600000> but
  was:<1773043200000>", and the fall-back day; `GetDerivedTripUseCaseCommonTest`'s three; `GetTripReportOfflineRegionsUseCaseCommonTest`'s
  two; `EntryContentsCommonTest`'s three).
- `:app:testDebugUnitTest`: "7891 tests completed, 21 failed, 24 skipped". 14 are CI's 14. 1 is the one predicted for the
  rig only: `GetDerivedTripUseCaseReadsTest` "with no zone given the day is the phone's own" (the rig is in
  America/Los_Angeles). 5 are the font-2.0 evening tests that fail on this rig at the base (below). **1 was not predicted:
  `TrackRecordingServiceSwipeAwayTest` "Record, Return, the ViewModel cleared, then a walk away from the start - the
  off-track notification is posted"** ("expected the off-track notification: the return was started on the screen, the
  screen is gone, and the walker moved away"; that case took 10.477 s where its eight neighbours took under 0.6 s each). It
  is not a red a plant produces, as far as I can establish: the test and the service it drives name none of the moved or
  planted code (`git grep`); the same class run alone on the same planted tree was green 3 times of 3 (0.48 s for that
  case each time); it was green in the head's full local run and in CI's plant run. The rig's load average was above 20
  during the full run. Its cause is not established beyond that (inferred: a wait that ran out under load). Named, not
  touched.

**Local checks at the head `41199a801`** (measured, `--no-daemon --max-workers=6`, one Gradle build of mine at a time):
- `:shared:compileKotlinJvm`, `compileCommonMainKotlinMetadata`, `compileKotlinIosSimulatorArm64`, `compileKotlinIosArm64`,
  and the two iOS test klibs (`compileTestKotlinIosSimulatorArm64`, `compileTestKotlinIosArm64`): compile.
- `:shared:jvmTest`: 214 of 214, the 31 new among them (7, 7, 9, 8).
- `assembleDebug`: "Verified: no test-only class or manifest entry in app-debug.apk." and "Verified: credits/software.json
  covers all 194 modules ...". `:app:assembleDebugAndroidTest`: green.
- `:app:testDebugUnitTest`: 7,891 tests, 5 failed, 24 skipped; `testDebugUnitTestOlderSdks`: 24 of 24. The 5, each read:
  `RouteCardOnNavigationCardFont20EveningTest`, `RouteCardOnNavigationCardShortFont20EveningTest` and
  `RouteCardOnNavigationCardShortFont20AfterSunsetTest` ("precondition: the navigation card's sundown line at this clock
  expected:<0> but was:<1>"), `RouteCardSundownStepsAsideFont20Test` ("precondition: the sundown line with no card
  expected:<0> but was:<1>") and `NextTurnRightPartSettlesTest` J7 ("precondition: the sundown line has left the card for
  room ... expected:<0> but was:<1>"). They are the five the planner's brief names as failing on this rig at the base
  (the rig's clock) and green in CI; all five are green in the head's CI run. I did not run the full suite at the base
  myself.
- One local failure of the build itself, outside this move: the first run of the unit-test compile in the base worktree
  ended "e: java.lang.OutOfMemoryError: Java heap space" in `:app:compileDebugUnitTestKotlin`, with other coders' builds
  sharing the 2 GB Kotlin compile daemon. Rerun with a daemon of its own (`-Pkotlin.daemon.jvmargs=-Xmx3000m` on the command
  line only, nothing committed), it compiled, and every later run used the same flag.

**For Forager-iOS to pin:** commit **`41199a80157e1dc59918f0220ef82db7fa132f59`** (run 51925369011, green), with
`git rev-parse 41199a801:shared` = **`1dfc111822ad545dd5d0417af2b9d8d03aca561e`**. Later commits on the branch change only
`docs/`, so the branch's head has the same `shared` tree. No `://` in `shared/src` apart from `GpxEncoder.kt`'s, which were
there before (measured with `grep`).

**What the iPhone gains from this piece:**
- `LocalDayRange`: a local day as the finds' day key and the half-open millisecond range, by the phone's own zone rules.
- `GetDerivedTripUseCase` and `DerivedTrip`: the day's finds (drafts too), tracks, waypoints and downloaded offline maps,
  for a new entry; and `OfflineRegionDayIndex` with its Room implementation over the shared DAO.
- `GetTripReportOfflineRegionsUseCase`: the offline maps whose tiles hold something the day produced, each at its own top
  zoom. This is the list Android's editor shows; the day index's list is shown nowhere on Android (section 1).
- `entryContentsOf` and `EntryContents`: the "In this entry" panel's arrangement, its groups' states, which switch settles
  which item, and the summary's counts (a walk's Start and End not counted as waypoints).
- 31 common tests to run, and `DayRecordsRoomContract` (4 cases) to subclass with its own database.
- Not in this piece: the entry's report and its map data (piece E), and the shell's lists (piece F).

## 7. Disclosures

**Confirmed (read or measured):** the base; every count, run, job, row, message and dex placement in sections 3 to 6; the
base's `$stable` values; that the two new `:app` classes are green at the base; that this branch shares only
`app/compose-stability-shared.conf` with `shared-journal-report` (252166d11) and `shared-routing-2` (8ff147a57) (`git diff
--name-only` against each from `cfd768478`); that no file of piece E or F was touched.

**Inferred, not checked:**
- That the remaining Compose difference (a track's or a find's row item compared with `equals`) changes no decision to
  redraw: read from the bytecode, not run.
- That CI's default zone is UTC (the prediction that depended on it held).
- That the unpredicted local red is a wait under load.
- That the iPhone's `LocalDate.toString()` gives the same day key as Android's for these reads: piece A's goldens cover the
  text, not this use.

**Could not determine:** the results of the common tests and of `DayRecordsRoomContract` on Forager-iOS's bundled and iOS
SQLite drivers, and whether iOS's zone data gives `LocalDayRangeCommonTest`'s milliseconds (piece A's
`theZoneDataIsTheGoldensTzdata` says which, if not); they run only after its re-pin. `DayRecordsRoomContract` itself has run
nowhere: its `:app` twin, `DayRecordsDatabaseTest`, has (the same cases, written twice).

**Premises that were wrong or incomplete:** none in the plan's section 4.D. One thing it does not say: the day index's
result has no reader on Android (section 1).

**Decided beyond scope, each named above:** two new `:app` test classes (as pieces B and C added theirs when a plant would
otherwise have bitten nothing); two of the six classes that read `$stable` 0 left out of the stability file, for the
planner to confirm; two common cases beyond the `:app` copies in `EntryContentsCommonTest` and two in
`GetTripReportOfflineRegionsUseCaseCommonTest`. `docs/audits/README.md` is not edited (a serialization point; the planner's).

**For the owner, before merge** (the planner's to carry; the owner's words on the earlier case, RECORD -2248, are "Accept
all four (Recommended)", and whether they reach this one is not mine to say): section 3's last paragraph. No class turned
unstable and no lambda lost its skip path; one comparison changed kind, and by reading the bytecode it changes no outcome.

## 8. Brought up to date with `pre-main` (after the planner accepted the piece as built)

The planner's ruling on section 3's choice (the planner's words): "leave `EntryWaypointItem` and `EntryOfflineMapItem`
unlisted, as you built it. The aim is `:app` bytecode as at the base; a header rule that changes three lambdas loses to that."

- `afddf6cb9`: a plain merge of `origin/pre-main` at `8dd595bac` (routing's move 2, PR #547). **No conflict**:
  `app/compose-stability-shared.conf` merged by itself, and no line of either side is missing or doubled (measured, `sort`
  and `comm` against both parents).
- `0f2654a7a`: a comment after this piece's four lines in that file, saying the two classes are left out on purpose and why
  (two `//` lines, to keep the file's line width; the planner asked for one). **This is the commit CI ran and the one to
  pin now:** `git rev-parse 0f2654a7a:shared` = **`5dde725f7e45a61f7f57d3eb0d1376579a37b6b1`**.

**`:app`'s bytecode, new base `8dd595bac` against `0f2654a7a`** (clean `compileDebugKotlin` of each): 3,281 and 3,251 class
files; the same 30 left and none was added; the same six differ (the two with the version string, and
`CartographyEntryEditScreenKt`, `CartographyEntryReportScreenKt`, `CartographyScreenKt`, `EntryContentsPanelKt`), and the
difference in each of the four is line for line the one section 3 reports (the normalised `javap` differences compared
with those of the first measurement). `skipToGroupEnd` 14/14, 15/15, 14/14, 4/4. `ItemRow`'s five calls pass no `$stable`,
as reported. Nothing else moved.

**Local, at `0f2654a7a`:** `assembleDebug` with both "Verified" lines; `:shared:compileCommonMainKotlinMetadata`;
`:app:assembleDebugAndroidTest` (its Kotlin compiled); `:shared:jvmTest` 338 of 338; both iOS test klibs compile;
`:app:testDebugUnitTest` 7,896 tests, 5 failed, 24 skipped, the 5 being the same font-2.0 evening tests with the same
sundown-line messages as in section 6, and no other; older SDKs 24 of 24.

**CI.** Baseline: run 51930320661, `push` on `pre-main` at `8dd595bac`, success. Head: run 51931644535, `workflow_dispatch`
on `shared-journal-day` at `0f2654a7a`, **success on attempt 2**.
- Attempt 1: every job green but Street (job 160561812230). There `testDebugUnitTest` passed whole; in the older-SDK task
  two classes failed in their class set-up, before any of their tests ran: `PhotoViewerSaveRawToFolderTest > classMethod` and
  `PhotoViewerSaveToFolderTest > classMethod`, each "java.lang.AssertionError at MavenArtifactFetcher.java:129 ... Caused by:
  java.io.IOException at HttpURLConnection.java:2034": Robolectric could not download an Android SDK jar. An outside
  failure, not a test result ("21 tests completed, 2 failed"; "1204 suites: {'tests': 7887, 'failures': 2, ...}"). No `e:`
  line. Rerun once (`gh run rerun --failed`).
- Attempt 2: Street, job 160579871521, green: "1204 suites: {'tests': 7890, 'failures': 0, 'errors': 0, 'skipped': 24}",
  against the baseline's "1202 suites: {'tests': 7878, ...}": +12.
- Build job 160561812239 (attempt 1, green): `testDebugUnitTest` 7,896 rows (7,872 pass, 24 skipped) against the baseline's
  7,884 (7,860 pass, 24 skipped); every baseline row present with the same outcome, exactly this piece's 12 added, all
  pass; older SDKs 24 and 24. The three "Verified" lines printed; no `e:` line.

Not repeated on the merged head: the plants (their run stands on `41199a801`) and the dex comparison.
