# The entry's report and its map data into `:shared` (piece E of dispatch 2026-12-26-02)

Dispatch: `prompts/preserved/2026-12-26-02-journal-storage-shared.md` on `records-after-173`, read whole. The plan for the six
pieces is `docs/audits/2026-12-26-shared-journal-storage.md`; I read sections 4 E, 5 to 8 and 12 (and the rest for context).
The accepted method is that of `docs/audits/2026-12-26-shared-journal-finds.md` (piece B) and
`docs/audits/2026-12-26-shared-journal-entries.md` (piece C), both read whole at `origin/pre-main`. Also read: `CLAUDE.md` (I
skipped the section its own text marks as restricted) and `.claude/skills/modular-code/SKILL.md`.

The owner's words behind the move, as the dispatch quotes them: "First release will be a finished port, so let's keep on with
the features"; "Everything except the camera"; **"Yes, start them (Recommended)"**. The planner's brief for this piece (the
planner's words, relayed): move the eight files with "no change to Android's behaviour, words or stored bytes"; dates through
`domain/time` (no `Comparable` on the common `LocalDate`); `domain/route/RouteFrame.kt` stays in `:app`; nothing of piece D,
piece F or routing is touched.

Marks: (read) opened at the commit named; (measured) run or counted by me; (inferred) my reasoning, not checked.

## 1. Pre-build

**Base and branch.** `origin/pre-main` is `cfd768478` (read, `git rev-parse` after `git fetch origin`), the merge of PR #546
(piece C on top of B and A). Branch `shared-journal-report` and folder `Forager/work/fg-journal-report` did not exist (checked);
made with `git worktree add -b shared-journal-report ... origin/pre-main` and pushed at the base.

**The files** (measured, `wc -l` at cfd768478: 8 files, 797 lines, the plan's own figures). Paths under
`app/src/main/java/com/zynergylabs/forager/app/`, each to the same path under
`shared/src/commonMain/kotlin/com/zynergylabs/forager/app/`, packages kept. The plan's section 4 E names four of them without
their folder; all eight are under `domain/` (read).

| File | Lines | What it declares | Platform dependency (read) |
|---|---|---|---|
| `domain/EntryReport.kt` | 204 | `EntryReport`, `HeightProfile` (4 variants), `HeightSample`, `EntryReportWaypoint`, `ProfileHeightLimit`, `PROVISIONAL_PROFILE_HEIGHT_LIMIT`, `entryReportOf`, `heightProfileOf`, `internal const MIN_POINTS_FOR_CLIMB`, a private helper | none |
| `domain/SeaLevelLabels.kt` | 63 | `ProfileTrack`, `HeightReference`, `internal fun profileTrackOf`, `ProfileLabels`, `HeightProfile.Drawn.seaLevelLabels` | none |
| `domain/GetCartographyEntryMapDataUseCase.kt` | 198 | the use case, `CartographyEntryMapData` | none (`foundOn.toString()` at `:95`, `:99` is the JDK's on Android, as before) |
| `domain/EntryMapFrame.kt` | 75 | `EntryMapFrame` (3 variants), three constants, `entryMapFrame` | none |
| `domain/GetJournalEntryHighlightsUseCase.kt` | 102 | `JournalEntryOnMap`, `HighlightedRecordKind`, `HighlightedRecord`, `JournalEntryHighlights`, the use case | `import java.time.LocalDate` (`:9`) |
| `domain/GetMapRecordsUseCase.kt` | 120 | `MapRecordKind`, `MapRecordReadFailure`, `MapRecords`, the use case | none |
| `domain/GetTracksUseCase.kt` | 10 | the use case | none |
| `domain/model/RecordGeometry.kt` | 25 | `RecordPoint`, `RecordPolyline`, `RecordRegion` | none |

**Everything they need is already in `:shared`** (measured, a `git grep` for each declaration): `CartographyEntry` and its
decisions, `GalleryPhoto`, `MushroomLogRepository`, `GetMushroomLogEntriesUseCase`, `GetGalleryPhotosUseCase`,
`FindLinkedPhotos` (pieces B and C); `Track`, `Waypoint`, `LatLng`, `Region`, `GeoBoundingBox`, `GeoDistance`,
`TrackRepository`, `KeptTrackPathRepository`, `OfflineMapRepository`, `ErrorLog`, `ComputeTrackStatisticsUseCase`,
`trackHeights`, `SeaLevelConverter`, `SeaLevelHeight` (earlier moves). No file of piece D, piece F or routing is needed.

**The one edit planned:** `GetJournalEntryHighlightsUseCase.kt:9`, `import java.time.LocalDate` becomes
`import com.zynergylabs.forager.app.domain.time.LocalDate` (a typealias of the same class on Android). No sort by date is in
these files (read), so the `toEpochDay()` ruling has nothing to apply to here. No number formatting, rounding, `Locale`,
`Math.` or `System.` call is in them (measured, `grep`); `Long.MAX_VALUE`, `Double.NEGATIVE_INFINITY`, `LinkedHashMap`,
`maxOf`, `minOf` are Kotlin's common library.

**What becomes public: nothing.** The brief expected `EntryReport.kt` and `SeaLevelLabels.kt` to be `internal` and to become
public. Read at the base: every class and function in them is already public except two declarations,
`internal const val MIN_POINTS_FOR_CLIMB` (`EntryReport.kt:192`) and `internal fun profileTrackOf` (`SeaLevelLabels.kt:23`).
Each is read only inside these two files (measured: `git grep -n 'MIN_POINTS_FOR_CLIMB\|profileTrackOf' -- app shared` gives
`EntryReport.kt:111`, `:177`, `:192` and `SeaLevelLabels.kt:23`; no test names either). Both files move together, so both
stay `internal`, now to `:shared`. The plan's "both `internal` today, so public in `:shared`" does not hold for the code.

**`domain/route/RouteFrame.kt` (section 8 of the plan)** imports `com.zynergylabs.forager.app.domain.EntryMapFrame` (`:3`) and
builds `EntryMapFrame.FitInsets` (`:14`). Package kept and the class public, so it compiles unchanged and stays in `:app`.

**Collisions.** `origin/shared-routing-2` (8ff147a57) touches no file of this piece (measured, `git diff --name-status
origin/pre-main...origin/shared-routing-2`); `shared-journal-day` had no remote branch when I looked. The one shared file is
`app/compose-stability-shared.conf` (append only). Common test fakes here carry the prefix `Report`.

**Tests.** No Android test leaves `:app`. Common copies (positions within 0.01 of 0,0; `kotlin.test`; camel-case names) of
`EntryReportTest` 9, `EntryMapFrameTest` 6, `CartographyEntryMapDataTest` 4, `GetJournalEntryHighlightsUseCaseTest` 5,
`GetMapRecordsUseCaseTest` 8; new common cases for `seaLevelLabels` (it has no headless test in `:app` today; its tests are
`HeightLabelsSeaLevelTest` and `S22WalkHeightTest`, Robolectric) and for `GetCartographyEntryMapDataUseCase` over fakes (its
`:app` test, 19 cases, is Robolectric with a real Room database and stays).

**Modular-code answers.** Files touched and sizes: the table above, plus lines appended to
`app/compose-stability-shared.conf`. Nothing goes past 800 lines. New files: tests only. No composition, Back or effect order
is touched.

**Order of commits:** this section; the base's `$stable` and bytecode measured; the renames alone; the edit; the
configuration lines the measurement asks for; the common tests; predictions; CI; the plants on `shared-journal-report-revert`;
the evidence.

Nothing here needs a ruling, so the build goes on.

## 2. As built

Commits on `shared-journal-report`, each pushed when made:
- `0d61d48d8` section 1.
- `4fd512599` **the renames alone**: 8 files, `git diff --stat -M` 0 insertions, 0 deletions, all R100.
- `c0b4bb67c` **the edit**: one line, the import at `GetJournalEntryHighlightsUseCase.kt:9`. No other line of the eight files
  changed, and no `:app` main file changed (`git diff --stat cfd768478 HEAD -- app/src/main`: only the eight renames out).
  `:shared` compiles for the JVM, the common metadata, `iosSimulatorArm64` and `iosArm64`.
- `3040a58d1` 22 lines appended to `app/compose-stability-shared.conf` (below).
- `ff81367a4` the common tests: `EntryReportCommonTest` 9, `EntryMapFrameCommonTest` 10 (the frame's 6 and
  `CartographyEntryMapData`'s 4), `GetJournalEntryHighlightsUseCaseCommonTest` 5, `GetMapRecordsUseCaseCommonTest` 8,
  `GetCartographyEntryMapDataUseCaseCommonTest` 10 (new, over fakes), `SeaLevelLabelsCommonTest` 6 (new), and the fakes in
  `ReportFakes.kt`. 48 cases. No seam was added: no `expect`, no interface, no new main file.

**Nothing became public** (section 1). `MIN_POINTS_FOR_CLIMB` and `profileTrackOf` are still `internal`.

**`$stable` at the base** (measured: a clean `:app:compileDebugKotlin` at `cfd768478`, `javap -p -c` on each class). The
eight files declared 46 classes in `:app`; 28 carry a `$stable` field:
- **23 read 0** (no instruction sets the field): `CartographyEntryMapData`, `EntryMapFrame.Fit`, `.FitInsets`, `.SinglePoint`,
  `EntryReport`, `EntryReportWaypoint`, `GetCartographyEntryMapDataUseCase`, `GetJournalEntryHighlightsUseCase`,
  `HeightProfile.Drawn`, `.NoTrack`, `.PointsUnavailable`, `.TooFewHeights`, `HeightReference`, `HeightSample`,
  `HighlightedRecord`, `JournalEntryHighlights`, `MapRecords`, `RecordPoint`, `RecordRegion`, `ProfileHeightLimit`,
  `ProfileLabels.Shown`, `ProfileLabels.Unsupported`, `ProfileTrack`.
- **5 read 8** (`bipush 8`): `GetMapRecordsUseCase`, `GetTracksUseCase`, `JournalEntryOnMap` (it holds a `LocalDate`),
  `MapRecordReadFailure` (a `Throwable`), `RecordPolyline`. Unstable in `:app`, so never listed.

**The configuration lines: 22 of the 23, and why not the 23rd.** I compiled `:app` clean with all 23 listed and compared
every class with the base (`javap -c -p`, constant-pool indices and branch offsets removed). One difference was not a
value-for-value replacement: in `EntryReportSummaryKt.EntryHeightProfile`, the remembered `semantics { ... }` lambda
(`ui/log/EntryReportSummary.kt:155`) compared its captured `shown: ProfileLabels.Shown?` with `Composer.changedInstance`
at the base and with `Composer.changed` (equality) with the lines in. Dropping the one line
`com.zynergylabs.forager.app.domain.ProfileLabels.Shown` gives the base's `changedInstance` back, and changes no other
class (measured). So that line is left out: listing it would have made `:app` compare by equality where it compared by
identity. Why the base compared a same-module class of two `Double`s by identity I did not determine.

Then each of the 22 was dropped in turn (22 clean compiles, each compared with the 22-line build; one compile ran out of
Java heap on the shared rig and was run again, clean). **Only three lines change `:app`'s bytecode today:** `EntryReport`
(`EntryReportSummaryKt`), `JournalEntryHighlights` (`MapDataRefreshKt`, `MapFanKt`, `MapLayersControls`,
`MapOverlayContent`, `SightingsMapKt`) and `MapRecords` (`MapLayersControls`). The other 19 change nothing in `:app` today
(no composable takes one as a parameter, and no `:app` class's `$stable` is computed from one); they are listed because
they were stable in `:app`, as the file's header says, so a composable that takes one later is compiled as it would have
been before the move. **For the planner:** if "only as needed" means only the three, the other 19 lines can go with no
change to today's `:app` classes.

**`:app` bytecode, base against head** (clean compiles at `cfd768478` and at the 22-line head, all 3,369 base classes):
- 46 classes are gone, exactly the 46 the eight files declared. None is new.
- 10 classes differ. 2 by the version string only (`AppUserAgent`, `AvailabilitySettingsUiKt`, as in every earlier move).
- The other 8: `CartographyEntryReportScreenKt`, `EntryReportSummaryKt`, `ComposableSingletons$MapSlotKt`,
  `MapDataRefreshKt`, `MapFanKt`, `MapLayersControls`, `MapOverlayContent`, `SightingsMapKt`. Every difference in them is one
  of two kinds, read instruction by instruction:
  1. a run-time read of a moved class's `$stable` (`EntryReport`, `HeightProfile.Drawn`, `JournalEntryHighlights`,
     `MapRecords`, each 0 at the base) is now the constant 0, or the `or` with it is dropped. `MapLayersControls.$stable`
     and `MapOverlayContent.$stable` were `JournalEntryHighlights.$stable | MapRecords.$stable | ...` and are now the rest
     of the same expression: the same value.
  2. where a composable chose at run time between `Composer.changed` and `Composer.changedInstance` for an `EntryReport`
     or `JournalEntryHighlights` parameter (by the bit its caller passed from that `$stable`), it now calls `changed`
     outright. The bit was 0 at the base, so `changed` is what ran. In `MapDataRefreshKt` one `remember` key check loses
     its `changedInstance` arm for the same reason.
- **No skip path is lost:** `skipToGroupEnd` and `shouldExecute` counts are the same in all 8 (15/14, 5/5, 2/2, 1/1, 2/1,
  0/0, 0/0, 2/1). **No `:app` class's `$stable` changes value. No parameter and no captured value changes from equality
  to identity or back.** So there is no Compose effect left for the owner to accept in this piece (measured on bytecode;
  not checked on a phone).
- The file `Forager_app_debug.kotlin_module` differs (the three moved file facades `EntryReportKt`, `SeaLevelLabelsKt`,
  `EntryMapFrameKt` left it), as expected.

**Stored bytes and words:** none of the eight files writes a row or holds a word shown on screen except the log line
"Couldn't read the finds for an entry's map; its photos linked to a find are left out." (tag `EntryMapData`), moved
unchanged and pinned by a common test. The one text they make from a date, `FindDecision.foundOn.toString()` for
`MushroomLogRepository.getForDay`, is the JDK's `LocalDate.toString()` on Android, the same call as before.

**One `:app` test added after the common tests, `91789438e`:** `GetCartographyEntryMapDataUseCaseTest` "a withheld waypoint
or offline region is never drawn, beside a kept one of each". Why is in section 3 (the probe). This is the code head:
**`91789438e`**, `git rev-parse 91789438e:shared` = **`d4179867756edc3936d96617ccc57987496e680e`**.

**Local checks at the head** (measured on the rig, `--no-daemon --max-workers=6`, one build at a time):
- `assembleDebug`: "Verified: no test-only class or manifest entry in app-debug.apk." and "Verified: credits/software.json
  covers all 194 modules on releaseRuntimeClasspath, and reproduces all 2 NOTICE files they carry."
- `:shared:compileCommonMainKotlinMetadata`, `:app:assembleDebugAndroidTest`, `:shared:compileTestKotlinIosSimulatorArm64`
  and `:shared:compileTestKotlinIosArm64`: BUILD SUCCESSFUL, no `e:` line (run at `ff81367a4`, the same main and common
  test code as the head).
- `:shared:jvmTest`: 231 of 231 (from the JUnit XML), the 48 new cases among them.
- `:app:testDebugUnitTest` at `ff81367a4`: 7,879 tests, 24 skipped, **5 failed**, each read: the five font-2.0 evening
  route-card and next-turn tests the brief names as the rig's clock. Each fails on its own precondition about the sundown
  line ("precondition: the navigation card's sundown line at this clock expected:<0> but was:<1>" in
  `RouteCardOnNavigationCardFont20EveningTest`, `RouteCardOnNavigationCardShortFont20EveningTest` and
  `RouteCardOnNavigationCardShortFont20AfterSunsetTest`; "the sundown line has left the card for room ..." in
  `NextTurnRightPartSettlesTest`; "the sundown line with no card" in `RouteCardSundownStepsAsideFont20Test`). No other
  failure. `testDebugUnitTestOlderSdks`: 24 of 24. The new `:app` case then ran in its class: 20 of 20.

## 3. Predictions (written before the head's CI run was read and before any plant ran)

**The reach of each candidate plant was measured first, with a probe, not a plant.** In the `-revert` worktree, uncommitted:
at each place a plant would go, one line that compared the real rule's input with the planted rule's and, where they would
differ, wrote the test on the stack to a file. Run over `:shared:jvmTest` and the whole `:app:testDebugUnitTest` at
`ff81367a4` (7,879 tests, the same 5 rig-clock failures and no other). The probe was then removed from saved copies,
checked with `sha256sum`, and `git status` was clean. What it found, by plant:

| Candidate | `:app` tests whose data reaches it |
|---|---|
| a left-out find counted | `EntryReportTest` (1 case), `CartographyEntryReportScreenTest` (1), `JournalEntryCardsTest` (1) |
| a kept offline region in the opening frame | `EntryMapFrameTest` (2), `CartographyEntryReportScreenMapTest` (4) |
| a withheld waypoint drawn | **none** |
| a withheld offline region drawn | **none** |
| a draft entry highlighted | `GetJournalEntryHighlightsUseCaseTest` (1) |
| the track being recorded drawn | `GetMapRecordsUseCaseTest` (1) |
| a withheld track drawn | `GetCartographyEntryMapDataUseCaseTest` (2), `TrackDeleteEntryRefsTest` (1) |

**A gap that was there before this move:** no `:app` test gave `GetCartographyEntryMapDataUseCase` a withheld waypoint or a
withheld offline region, so a use case that drew one turned nothing red in CI. The `:app` case added in `91789438e`
closes it for both (and the common test holds it for the iPhone).

**E1, head** (`workflow_dispatch` on `shared-journal-report`). Baseline: the `push` run on `pre-main` at `cfd768478`, run
51922414254. Every base row present with the same outcome, plus exactly 1 added, passing:
`GetCartographyEntryMapDataUseCaseTest` "a withheld waypoint or offline region is never drawn, beside a kept one of each".
Older-SDK task unchanged. Street: its base count plus 1. No `e:` line. Every other job green.

**E3, head.** In the debug APK every class the eight files declare (the 46 of section 2, and any class D8 makes for
them) is in the dex that holds `:shared`'s classes, beside `GeoDistance`, and in no other. No class is added and none
removed.

**E2, the plants:** six commits on `shared-journal-report-revert`, on top of the head, never to merge, run together in
one CI run. For each: the edit, every test predicted red with its message, and the tests the probe reached that stay
green and why.

- **P1, a left-out find counted** (`EntryReport.kt:140`: `findCount = entry.findDecisions.size`). Red:
  - `EntryReportTest` "the tiles add up the included tracks' snapshots and count the included finds, never a left-out one"
    ("expected:<2> but was:<3>").
  - `CartographyEntryReportScreenTest` "the page lists no finds, tracks, waypoints or offline maps, only the tiles" (the
    Finds tile reads "2": Compose's "Failed to assert the following", naming the text '1').
  - Green though reached: `JournalEntryCardsTest` "touching a card at several points opens that entry" (it opens an entry
    with a left-out find, and asserts only which entry opened).
- **P2, a kept offline region in the opening frame** (`EntryMapFrame.kt:63`: `val points = data.allPoints`). Red:
  - `EntryMapFrameTest` "regions only frame nothing, and the same regions with a waypoint frame the waypoint" ("expected
    null, but was:<SinglePoint(at=LatLng(lat=47.0, lng=-120.0), zoom=16.0)>").
  - `EntryMapFrameTest` "regions plus a find frame the find alone, the region ignored" (expected the `SinglePoint` at the
    find, was a `Fit` with north 47.0 and east -120.0).
  - `CartographyEntryReportScreenMapTest` "the entry map asks to open framed on its kept track and find, never its kept
    region" (expected the `Fit` with north 45.25 and east -122.47, was a `Fit` with north 47.0 and east -120.0).
  - Green though reached, in `CartographyEntryReportScreenMapTest`: "offline regions reach the map's overlay content when
    something else resolved alongside them" (asserts the circles, not the frame), "a kept offline region alone renders no
    map section" (the map is gated by `isEmpty`, `CartographyEntryReportScreen.kt:400`, not by the frame) and "the offline
    coverage check is asked about the day's own points, never a region's own centre" (the check is handed
    `drawablePoints`).
- **P3, a withheld waypoint drawn** (`GetCartographyEntryMapDataUseCase.kt:105`: the waypoint markers without
  `.filter { it.kept }`). Red:
  - `GetCartographyEntryMapDataUseCaseTest` "a withheld waypoint or offline region is never drawn, beside a kept one of
    each" ("only the kept waypoint expected:<[RecordPoint(recordId=w-kept, ...)]> but was:<[... w-kept ..., ...
    w-withheld ...]>"). Nothing else: the probe reached no other `:app` test.
- **P4, a draft entry highlighted** (`GetJournalEntryHighlightsUseCase.kt:63`: `entries.filter { it.shownOnMap }`). Red:
  - `GetJournalEntryHighlightsUseCaseTest` "drafts are never highlighted, even with shownOnMap set, and hidden saved
    entries are not either" (expected `JournalEntryHighlights.NONE`, was one with `shownEntries=[JournalEntryOnMap(entryId=
    entry-draft, date=2026-09-12)]`). Nothing else: the Maps tab hands this use case `cartographyUiState.entries`
    (`AvailabilityScreen.kt:359`), and no `:app` test's list held a shown draft.
- **P5, the track being recorded drawn** (`GetMapRecordsUseCase.kt:112`, the line
  `if (track.endedAtEpochMillis == null) return@mapNotNull null` removed). Red:
  - `GetMapRecordsUseCaseTest` "the track being recorded is left out of Tracks until it has ended" ("expected:<[]> but
    was:<[RecordPolyline(recordId=recording, points=[LatLng(lat=44.28, lng=-122.3), LatLng(lat=44.31, lng=-122.31)])]>").
- **P6, a withheld track drawn** (`GetCartographyEntryMapDataUseCase.kt:83`: `for (decision in entry.trackDecisions)`).
  Red:
  - `GetCartographyEntryMapDataUseCaseTest` "a withheld track's saved path is not drawn" (an `assertTrue` with no message).
  - `TrackDeleteEntryRefsTest` "a withheld entry has the saved path but does not draw it" ("but a withheld decision is
    never drawn expected:<[]> but was:<[RecordPolyline(recordId=track-1, ...)]>").
  - **Green though reached, and it should not be:** `GetCartographyEntryMapDataUseCaseTest` "a withheld (not kept) track is
    never resolved, even if it still exists". Its track is stored with no points (`:251`), so a use case that does
    resolve it still draws nothing and the `assertTrue(result.trackPolylines.isEmpty())` passes either way. The test
    cannot fail on its own rule (CLAUDE.md, "a check that passes because it never saw the data that could fail it"). Not
    touched here; reported. The common test's withheld track has two points, so it does tell.
- **Totals in CI:** exactly these 10 red in `testDebugUnitTest` (2 + 3 + 1 + 1 + 1 + 2) and the same 10 in Street; none in
  the older-SDK task; no `e:` line.
- **Locally, `:shared:jvmTest` on the revert worktree:** 8 red of 231: `EntryReportCommonTest.theTilesAddUp...` (P1);
  `EntryMapFrameCommonTest.regionsOnlyFrameNothing...` and `.regionsPlusAFindFrameTheFindAlone...` (P2);
  `GetCartographyEntryMapDataUseCaseCommonTest.keptWaypointsAndOfflineRegionsComeFromTheEntrysOwnSnapshots...` (P3);
  `GetJournalEntryHighlightsUseCaseCommonTest.draftsAreNeverHighlighted...` (P4);
  `GetMapRecordsUseCaseCommonTest.theTrackBeingRecordedIsLeftOut...` (P5);
  `GetCartographyEntryMapDataUseCaseCommonTest.aKeptTrackDrawsItsLivePointsWithItsIdAndAWithheldTrackIsNeverDrawn` and
  `.aDeletedTrackDrawsThePathSavedForThisEntry...` (P6). `SeaLevelLabelsCommonTest` stays green: no plant is in
  `SeaLevelLabels.kt`.
- **Not planted:** `seaLevelLabels`, `GetTracksUseCase` (one line) and `RecordGeometry` (three data classes).

## 4. Evidence, against section 3

**Runs.**
- Baseline: run 51922414254, `push` on `pre-main` at `cfd768478`, success, every job (build job 160532578970, Street
  160532578995).
- Head: run 51927512800, `workflow_dispatch` on `shared-journal-report` at `252166d11` (the code head `91789438e` plus two
  commits that change only this report). **Success on attempt 2.**
  - Attempt 1: every job green but "Build, test, publish APK" (job 160548801193). Its `testDebugUnitTest` finished
    green; in `testDebugUnitTestOlderSdks` two classes failed **before any of their tests ran**, both at class set-up with
    "Failed to fetch maven artifact org.robolectric:android-all-instrumented:13-robolectric-9030017-i7"
    (`AlertDeliveryOutcomeTest > classMethod`, `AndroidAlertDeliveryTest > classMethod`; `MavenArtifactFetcher`,
    `java.io.IOException` from `HttpURLConnection`). A failed download from outside, so those 11 tests were not run: not a
    test result. No `e:` line and no 429 in the log. Reran with `gh run rerun --failed` (GitHub reran every job).
  - Attempt 2: build job 160558943550 and Street 160558945018 green, and the release, lint, Worker, cutter and style jobs.
    The debug-only job is skipped, as on every branch but `pre-main` and `main`. This is the first of the two reruns
    the rule allows; a second was not needed.
- Plants: run 51927571361, `shared-journal-report-revert` at `72c9b709f` (P1 `d2f049456`, P2 `bfcf8d1a2`, P3 `177943fb8`,
  P4 `b9ac4acf8`, P5 `f0e427f89`, P6 `72c9b709f`, on `252166d11`). One attempt. Build (job 160548992340) and Street
  (160548992045) red as planted; release, lint, Worker, cutter and style green. No `e:` line, no 429 and no failed fetch
  in either red job's log.

**E1: held.** Read from both runs' `unit-test-report` artifacts and compared by task, class and name. Base:
`testDebugUnitTest` 7,879 rows (7,855 pass, 24 skipped), `testDebugUnitTestOlderSdks` 24. Head, attempt 2: 7,880 rows
(7,856 pass, 24 skipped) and 24. Every base row is present with the same outcome; exactly 1 row is added and it passes,
`GetCartographyEntryMapDataUseCaseTest` "a withheld waypoint or offline region is never drawn, beside a kept one of each".
(Attempt 1's `testDebugUnitTest` rows were the same 7,880.) Street: base "1200 suites: 7873 tests, 0 failures, 24
skipped"; head 1200 suites, 7,874, 0 failures, 24 skipped, in both attempts: +1. No `e:` line in the head's build or Street
log. In the head's build job: "Verified: no test-only class or manifest entry in app-debug.apk.", "Verified:
credits/software.json covers all 194 modules on releaseRuntimeClasspath, and reproduces all 2 NOTICE files they carry.",
"Verified: app/schemas/ is exactly what the build exported."; `:shared:compileCommonMainKotlinMetadata` and
`:app:assembleDebugAndroidTest` green.

**E3: held** (`dexdump` on both runs' `app-debug-apk`). 27 dex files and 46,850 classes in both; no class only in one.
Exactly 46 classes are in a different dex file, and they are exactly the 46 the eight files declare: 43 from
`classes12.dex` and 3 from `classes21.dex` (`RecordPoint`, `RecordPolyline`, `RecordRegion`), all now in `classes2.dex`,
where `GeoDistance` is.

**E2: held, exactly as predicted.**
- In CI, the plant's build job: "7880 tests completed, 10 failed, 24 skipped". Compared row by row with the head's attempt
  2, exactly the 10 predicted rows went from pass to fail and no other row changed; the older-SDK task is 24 of 24. Street:
  "7850 tests completed, 10 failed, 24 skipped", the same ten. Each message, as predicted:
  - P1: `EntryReportTest` "the tiles add up ..." ("expected:<2> but was:<3>"); `CartographyEntryReportScreenTest` "the page
    lists no finds, tracks, waypoints or offline maps, only the tiles" ("Failed to assert the following: (Text + InputText
    + EditableText contains '1' (ignoreCase: false))", on the node tagged `entry-tile-Finds`).
  - P2: `EntryMapFrameTest` "regions only frame nothing ..." ("expected null, but was:<SinglePoint(at=LatLng(lat=47.0,
    lng=-120.0), zoom=16.0)>") and "regions plus a find frame the find alone ..." ("expected:<SinglePoint(at=LatLng(lat=
    45.51, lng=-121.71), zoom=16.0)> but was:<Fit(bounds=GeoBoundingBox(north=47.0, south=45.51, east=-120.0,
    west=-121.71), paddingDp=48, maxZoom=17.0)>"); `CartographyEntryReportScreenMapTest` "the entry map asks to open
    framed on its kept track and find, never its kept region" (expected north 45.25 and east -122.47, was north 47.0
    and east -120.0).
  - P3: `GetCartographyEntryMapDataUseCaseTest` "a withheld waypoint or offline region is never drawn ..." ("only the kept
    waypoint expected:<[RecordPoint(recordId=w-kept, ...)]> but was:<[... w-kept ..., RecordPoint(recordId=w-withheld
    ...").
  - P4: `GetJournalEntryHighlightsUseCaseTest` "drafts are never highlighted ..." (expected the empty highlights, was one
    naming `entry-draft`).
  - P5: `GetMapRecordsUseCaseTest` "the track being recorded is left out of Tracks until it has ended" ("expected:<[]>
    but was:<[RecordPolyline(recordId=recording, points=[LatLng(lat=44.28, lng=-122.3), LatLng(lat=44.31,
    lng=-122.31)])]>").
  - P6: `GetCartographyEntryMapDataUseCaseTest` "a withheld track's saved path is not drawn" (`java.lang.AssertionError`,
    no message); `TrackDeleteEntryRefsTest` "a withheld entry has the saved path but does not draw it" ("but a withheld
    decision is never drawn expected:<[]> but was:<[RecordPolyline(recordId=track-1, points=[LatLng(lat=45.1,
    lng=-122.5)])]>").
  - The tests predicted to stay green though reached did: among them `GetCartographyEntryMapDataUseCaseTest` "a withheld
    (not kept) track is never resolved, even if it still exists", green with P6 in. It cannot fail on its rule.
- Locally, on the revert worktree at `72c9b709f` (no `e:` line in the build log): `:shared:jvmTest` 8 red of 231, exactly
  the eight named in section 3, each with a message naming its planted value (for example
  `EntryMapFrameCommonTest.regionsOnlyFrameNothing...`: "expected null, but was:<SinglePoint(at=LatLng(lat=0.0099,
  lng=-0.0099), zoom=16.0)>"); `:app:testDebugUnitTest` 7,880 tests, 15 failed: the same 10, and the 5 rig-clock tests of
  section 2; older-SDK task 24 of 24.
- The plants live only on `shared-journal-report-revert`. The head's worktree was never edited by a plant or by the probe
  (`git status` clean but for `third_party/brouter/build/`, a build output that was never added).

## 5. For Forager-iOS

**To pin:** commit **`252166d11407cac4c7f2d51aa8d7fb6dc6e5c575`** (run 51927512800, green on attempt 2), with
`git rev-parse 252166d11:shared` = **`d4179867756edc3936d96617ccc57987496e680e`**, the same tree as the code head
`91789438e`. Later commits on the branch change only this report. No `://` in `shared/src` apart from `GpxEncoder.kt`'s,
which were there before (measured, `git grep`).

**What the iPhone gains from this piece:**
- **The entry's report:** `entryReportOf` and its figures (`EntryReport`: distance, time out, climb, finds, the height
  profile, the waypoint rows), `heightProfileOf` (the one rule the entry report and a track sheet draw heights by), and
  the provisional height limit.
- **The height chart's labels:** `seaLevelLabels` with `ProfileTrack`, `HeightReference` and `ProfileLabels`, over the
  shared `SeaLevelConverter` (the iPhone supplies its own converter behind that interface).
- **The entry's map data:** `GetCartographyEntryMapDataUseCase` and `CartographyEntryMapData` (kept tracks with the
  saved path when the track is gone, kept finds, kept waypoints, attached photos less those a saved, located find links
  to, kept offline regions; `isEmpty`, `drawablePoints`, `allPoints`), and where that map opens: `entryMapFrame` and
  `EntryMapFrame`.
- **The Maps tab's records and highlights:** `GetMapRecordsUseCase` with `MapRecords` (and `withoutPending`),
  `GetTracksUseCase`, `GetJournalEntryHighlightsUseCase` with `JournalEntryHighlights`, and the record geometry
  (`RecordPoint`, `RecordPolyline`, `RecordRegion`).
- **48 common tests to run** (`jvmTest`, `iosSimulatorArm64Test`): `EntryReportCommonTest` 9, `EntryMapFrameCommonTest` 10,
  `GetCartographyEntryMapDataUseCaseCommonTest` 10, `GetJournalEntryHighlightsUseCaseCommonTest` 5,
  `GetMapRecordsUseCaseCommonTest` 8, `SeaLevelLabelsCommonTest` 6. None needs a database.
- **Still not there:** the day's records for a new entry (piece D), the shell's lists and counts (piece F), and
  `domain/route/RouteFrame.kt`, which stays in `:app` and compiles unchanged against the moved `EntryMapFrame`.

**For the merge.** `git merge-tree` of this head with `origin/pre-main` at `8dd595bac` (routing's move 2, merged while
this piece was built) gives no conflict, and the merged `app/compose-stability-shared.conf` holds every line (193). With
`origin/shared-journal-day` at `0f2654a7a` (piece D, not merged) the one conflict is that file, both appending at its
end: keep every line. Neither merge was made here, and CI was not run on a merged tree.

## 6. Disclosures

**Confirmed (read or measured):** the base; every line count, import and caller cited; that every dependency of the eight
files is in `:shared`; the `$stable` values at the base; the class-by-class comparison and the 22 drop-one compiles; every
count, run, job, row and dex placement in sections 2 to 4; the probe's reach table; the local results.

**Inferred, not checked:**
- That the bytecode differences of section 2 change nothing a user can see or measure (same values, same calls at run
  time by the base's own bits); not checked on a phone.
- That the new `:app` case is green at the base (the use case's file is an R100 rename, so its text is the base's).
- That the iPhone's `LocalDate.toString()` gives `getForDay` the text Android gives it for the dates a journal holds
  (piece A's goldens cover the text; no test here runs on iOS).

**Could not determine:**
- Why the base compares `ProfileLabels.Shown` by identity in `EntryHeightProfile`'s semantics lambda although its `$stable`
  read 0 (section 2). The line is left out so that it still does.
- The results of the 48 common tests on iOS: both iOS test compiles pass here; the tests run only in Forager-iOS.

**Premises that were wrong or incomplete:**
- "`EntryReport.kt` and `SeaLevelLabels.kt` are `internal` today and become public": they hold one `internal` declaration
  each, read only inside the two files; nothing became public.
- The plan's "`$stable` read 0, so list it" does not hold for `ProfileLabels.Shown`: listing it changes a comparison in
  `:app` (section 2).
- The brief's "five font-2.0 evening route-card/next-turn tests fail on this rig": confirmed, the same five, each on its
  own sundown-line precondition.

**Decided beyond scope (each named above):**
- 19 of the 22 configuration lines change nothing in `:app` today; kept by the file's stated purpose, offered to the
  planner to trim (section 2).
- One `:app` test case added (`91789438e`), to close a gap the probe found.
- The reach probe: local, uncommitted, removed from saved copies and checked with `sha256sum`.
- Two new common test classes beyond the `:app` copies (`GetCartographyEntryMapDataUseCaseCommonTest`,
  `SeaLevelLabelsCommonTest`).

**Reported, not touched:**
- `GetCartographyEntryMapDataUseCaseTest` "a withheld (not kept) track is never resolved, even if it still exists" cannot
  fail on its own rule: its track has no points (section 3, P6).
- One local compile ran out of Java heap during the drop-one runs on the shared rig ("java.lang.OutOfMemoryError: Java
  heap space" in the Kotlin compiler); run again, clean. No other build of mine failed.
