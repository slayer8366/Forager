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
