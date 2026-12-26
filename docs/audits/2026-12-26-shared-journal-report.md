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
