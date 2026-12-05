# Review: the abandoned-track rule into `:shared` (`shared-abandoned-tracks`)

Reviewed: head `a866b2a99` (code `c61d70100`) against `pre-main` `2e4199692`. Dispatch
`2026-12-05-03-abandoned-tracks-shared.md` (branch `records-after-173`), RECORD -2295, the move's report, and the
way-back move's report for the standard earlier moves. A different reviewer from the coder. Local read plus `gh` logs;
nothing was built here, so compile claims below rest on CI logs, not on my own build.

**Verdict: no blocking finding.** One should-fix (a report claim worded too strongly), four notes, and one point for the owner.

## 1. Is the move pure? Yes.

- Renames: `git diff -M --stat pre-main..443e9019d` shows three renames and 0 insertions and 0 deletions apart from the report. I also
  md5-summed the pre-main blobs against the shared files at the head: `EndAbandonedTracksUseCase.kt` (feb41bc0...) and
  `AbandonedTrackSweepOnce.kt` (8d285225...) are identical to pre-main. They are untouched by `c61d70100` too.
- `ErrorLog.kt` is the only code-adjacent edit: six comment lines (three out, three in): `android.util.Log`,
  `AvailabilityViewModel` and `TrackRecordingViewModel` links (`shared/.../ErrorLog.kt:7-8`) and the `[AvailabilityViewModel]` link
  (`:13`) become backticked text. The declaration (`:25-27`) is unchanged. `[CurrentTimeProvider]` (`:9`) still resolves, since
  `CurrentTimeProvider.kt` is in `:shared`.
- `app/compose-stability-shared.conf`: +3 lines (`AbandonedTracksSweep`, `EndAbandonedTracksUseCase`, `EndedAbandonedTrack`). Matches the report.
- Whole-branch diff outside `docs/`: those five paths only (read with `git diff --stat -M`).
- Package: `com.zynergylabs.forager.app.domain` on all three, before and after (line 1 of each).
- Nothing Android/JVM-only in commonMain. Imports in the three files: only `kotlinx.coroutines.sync.Mutex` and `withLock`
  (`AbandonedTrackSweepOnce.kt:3-4`), both multiplatform. `grep` for `System`, `Thread`, `synchronized`, `@Volatile`, `java.`,
  `android.`, `Log.`, `String.format`, `Math`, `Instant`, `UUID` and `Regex` in the two moved files found nothing; the only `Log`
  hits are `errorLog.w(...)` calls (`EndAbandonedTracksUseCase.kt:104`, `:124`). `ErrorLog.kt` contains one `fun interface` with one
  method `w(tag: String, message: String, error: Throwable)` and no body at all: `Throwable` is a Kotlin common type. It cannot
  fail to compile for Kotlin/Native on its own account. The only `android.util.Log` use is outside, in the Android implementation
  lambda at `app/.../AppContainer.kt:211`.
- Mutex use: `mutex.withLock` over a `var done` is fine on Native (the new memory model is the default).
- Unverified: a real iOS (Kotlin/Native) compile. CI has only `:shared:compileCommonMainKotlinMetadata` (`.github/workflows/ci.yml:183`),
  which the report itself says is not an iOS compile; the report discloses it. Given the evidence above I expect it to pass.

## 2. Was moving `ErrorLog` right, against an interface?

`ErrorLog` already was a one-method `fun interface`; moving it is the interface move. Alternatives were a new interface (edit to
the rule's constructor and to 62-odd callers) or `RecordingLog` (exists in `:shared`, different shape). The coder's choice keeps
every caller untouched (`grep -l ErrorLog` finds 64 files under `app/src/main` and `shared/src` combined; I did not reconcile that with the
brief's 62 main users, the difference being the wiring and the shared rule file). Rating: **right call, minor
naming cost, ship**.

What iOS gets (inferred from Kotlin/Native's Objective-C export, not tested here): a protocol `ErrorLog` (prefixed by the framework
name) with one method `w(tag:message:error:)` taking an `NSString`, `NSString` and `KotlinThrowable`. Swift cannot pass a closure for
a Kotlin `fun interface`; iOS writes a small class conforming to the protocol. `:shared` now holds two logging interfaces (`RecordingLog`, with `info` and `warn`, and `ErrorLog`, with `w`), different in shape; unifying is a later choice. The method name `w` is Android's "warn" verb and is
unhelpful in Swift; the name now becomes shared API, and renaming later costs 62+ files in `:app`. That is the lasting cost. The
dispatch's own constraint (a pure move, unchanged package) argues for leaving it; renaming can be its own move. Also the severity
contract (always warn level) is only in the doc: iOS may log at whatever level it likes.

**Owner:** not required to rule. Worth one line in the iOS record that `ErrorLog.w` is the shared name, so W5 does not invent a second.

## 3. Evidence

All read with `gh api .../actions/jobs/<id>/logs` (`gh run view --log` returned partial logs for the reruns).

- Run 47485586039 (c61d70100): conclusion success; 7 jobs success, the 8th (debug-only sources) skipped as it does off pre-main/main.
  Build job log: `:shared:compileCommonMainKotlinMetadata` BUILD SUCCESSFUL.
- Run 47491322731 (a866b2a99): success, same jobs. Head differs from c61d70100 only in `docs/` (read: diff stat above).
- Baseline 47471723395 (pre-main 2e4199692): success, all 8 jobs.
- Plant 47485603511 (41407f4f2, `shared-abandoned-tracks-revert`): failure on Build and Street (and lint on a Maven 429, rerun green,
  read in the report only for the Maven cause; I saw lint "success" on the run's final state). The plant diff against c61d70100 is
  exactly two edits: `<` to `<=` at `EndAbandonedTracksUseCase.kt:100` and the removal of `done = true` at
  `AbandonedTrackSweepOnce.kt:55`. Both are real behavioural changes of the rule, not cosmetic. The head's lines at those places hold
  the unplanted code (read).
- The 4 reds: Street job 145566408910 and build rerun 145574878713 both list exactly `AbandonedTrackSweepOnceTest` (two tests),
  `EndAbandonedTracksUseCaseTest` "a track started in this process is left open, at the cut-off and after it", and
  `TrackRecordingSwipeAwayTest` "a second ViewModel in the same process does not run the sweep again". "7703 tests completed, 4
  failed, 24 skipped" (build) and "7673 tests completed, 4 failed, 24 skipped" (Street). Matches the prediction by name. Each plant maps
  to its tests (P1 to the cut-off test, P2 to the three "once" tests). Good plants: each cuts a clause the owner ruled on.
- The 7,727 equality claim and the dex claim (9 classes moved `classes12.dex` to `classes2.dex`, one synthetic `$$ExternalSyntheticLambda0`):
  **not re-derived**; they depend on the coder's scratch scripts and APK artifacts, which are not committed. The independent
  support I could check is that the move run's build job passes with the same test totals as the planted run's 7,703 + 24 = 7,727
  (read). I consider the numbers plausible and consistent, not proven by me. The synthetic-lambda explanation is sound: the default
  `onSwept` lambda in `AbandonedTrackSweepOnce` becomes a D8 synthetic in whichever module holds it.
- `$stable`: `TrackRecordingLists` changes from "runtime" to "unstable" in the Compose report with the same value 8. I judge this not a
  behaviour change, because the value is 8 either way and the report says the dex differs only by a constant replacing five
  `sget`/`or-int` (the coder's dexdump; I did not read bytecode). The mechanism (the field types now live in a module whose
  stability the compiler resolves differently) is my inference.
  The three stability lines make moved classes stable as before. Composable metrics equal (475, skippable 994).

## 4. Untouched files

`TrackRecordingService.kt` and everything under `ui/`: `git diff --name-only pre-main..head | grep -E 'TrackRecordingService|/ui/'`
returns nothing. Confirmed. 

## Findings

**Blocking:** none.

**S1 (should-fix, report wording).** Section 13 calls moving `ErrorLog` "unedited" and "the only shape that is a pure move"; the
shipped move edits its comment (section 9, stated openly). Reword section 13 to say "unedited apart from the comment edit" so the record
is not later cited as byte-identical for `ErrorLog.kt`.

**N1.** The `ErrorLog` method name `w` is now shared API for iOS (see 2); a rename later touches 62+ files. Record it so it is chosen on purpose.

**N2.** No real iOS compile of the three files; CI's metadata compile does not catch Native-only failures. Judged safe by inspection (1);
Forager-iOS's pin build is the proof.

**N3.** The E1 (7,727) and E3 (dex) results rest on uncommitted scratch scripts and artifacts that I could not re-run. If the
record should be reproducible, commit the scripts or state the figures as the coder's.

**N4.** `TrackRecordingLists` flips to "unstable" in the Compose report though its `$stable` value is unchanged (8); anyone reading
the report diff should expect that line.

**For the owner:** nothing blocking. Optional: whether `ErrorLog.w` is the name iOS should program to (N1). Nothing else needs a ruling.
