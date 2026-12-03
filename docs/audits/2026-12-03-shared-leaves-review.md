# Independent review: `shared-leaves` (dispatch 2026-12-03-03)

Reviewer: independent (did not build it). Reviewed `origin/pre-main` 3d763ef31 .. `origin/shared-leaves` 045bf5850 (code last
changed at 767dd6ee8; 03307c3bd and 045bf5850 touch `docs/` only, checked by `git diff --stat 767dd6ee8 045bf5850 -- . ':!docs'`).
Method: git diffs, JDK 21 source (`src.zip`), my own differential programs, CI logs and jobs through `gh api`, merge trials with
`git merge-tree`. The builder's report was read after, for claims to check.

## Verdict

No blocking finding. The move is what it says. Two should-fix items (one test gap, one merge conflict to resolve in order) and notes.

## Blocking

None.

## Should-fix

**S1. The committed tests do not pin `QueueEntryHeap`'s tie order.** (result of my mutation run below.) The report's proof of tie
order (section 3.4) is a scratch differential test that was never committed, and CI's planted change P2 (`joinsOnRoute += 2`,
`TrackSelfJoin.kt`) is not a heap change. I changed the sift-up's `x.compareTo(e) >= 0` to `> 0` (ties rise above their parent: a different tie order) in a scratch worktree of 045bf5850 and ran `:app:testDebugUnitTest` for `TrackSelfJoinTest` (13), `RouteHomeTest` (12), `PathHomeTest` (11), the find-way-home tests and `TrackRecordingViewModelTest` (result files written during the run): 0 failures, exit 0. The committed tests that call `joinedTrackRoute` do not distinguish the two tie orders. (The builder's own control for this, section 3.4, failed only in uncommitted scratch tests.)
Consequence: a later edit to the heap's sift rules would not be caught by CI, and this class exists only to preserve that order.
Fix: commit the differential test (or a fixed tie case with the expected `route`) next to `TrackSelfJoinTest`.

**S2. Merge with `shared-database` conflicts in `shared/build.gradle.kts`.** `git merge-tree --write-tree origin/shared-leaves
origin/shared-database`: `CONFLICT (content): Merge conflict in shared/build.gradle.kts` (`ci.yml` auto-merges). Both add a
`sourceSets` block (leaves: `commonMain.dependencies { implementation(libs.kotlinx.coroutines.core) }`, database:
`sourceSets { commonMain { dependencies { implementation(libs.androidx.room.runtime) } } }`). The resolution is mechanical (both
`implementation` lines in one `commonMain` dependencies block), but whoever merges second must do it and re-run the metadata step,
because the database branch puts KSP/Room into the same module the new step compiles. Merge order is RECORD -2248's.

## Notes

**N1. Bit-identity of `GeoDistance` (checked, holds).** JDK 21 `Math.java` (`src.zip` lines 163, 169, 293, 309):
`DEGREES_TO_RADIANS = 0.017453292519943295`, `RADIANS_TO_DEGREES = 57.29577951308232`, `toRadians = angdeg * DEGREES_TO_RADIANS`,
`toDegrees = angrad * RADIANS_TO_DEGREES`. The branch's constants (`GeoDistance.kt`, the two `private const val`) are the same
literals. My program: 20,000,000 inputs (uniform in degrees, raw random bit patterns, gaussians), both directions, compared by raw
bits: 0 differences. `Math.PI/180.0` and `180.0/Math.PI` equal the constants. `Math.PI` -> `kotlin.math.PI` is the same double. All 19
call sites in the diff were replaced (no `Math.` left in the file). `internal` -> public on `metersPerDegree` and `MetersPerDegree`
only; `EARTH_MEAN_RADIUS_METERS` stays internal. Caveat the report already states: Android's libcore `Math` was not read; and
`sin`/`cos`/`atan2` are the platform's on iOS (not this repository's half).

**N2. `QueueEntryHeap` (checked, holds).** Compared with JDK 21 `PriorityQueue.siftUpComparable` and `siftDownComparable`: sift-up
breaks on `x.compareTo(parent) >= 0`; `poll` takes index 0, removes the last element as `x`, `n = size-1`, `half = n ushr 1`, picks the right child only if
`right < n && left.compareTo(right) > 0`, stops on `x.compareTo(c) <= 0`. Line for line equal (`TrackSelfJoin.kt:190-232`). My own
differential (Java transcription of the Kotlin, ties drawn from 2..5 values, interleaved add/poll, 20,000 seeds): 3,640,516 polls,
0 differences in the element returned (identity, not value). `QueueEntry.compareTo` is unchanged, so ties are as before.
(My transcription is Java, not the Kotlin class itself; the Kotlin is a direct reading of the same code.)

**N3. `floorDiv` (checked, holds).** `kotlin-stdlib-2.4.21` `NumbersKt__FloorDivModKt.floorDiv(long,long)` is `q = a/b; if ((a xor b) < 0
&& q*b != a) q--`: JDK's rule. My program: boundaries (`Long.MIN_VALUE`, `MAX_VALUE`, around +-60000, signs of both) and 10M random
negative-and-positive numerators against `Math.floorDiv`: 0 differences. Smart cast of `decidedAtEpochMillis` in `AlertDelivery.kt:88`
works because it is a same-module constructor `val`.

**N4. The test line.** `TrackRecordingViewModelTest.kt:1448`: `track.endedAtEpochMillis == null || track.endedAtEpochMillis >=
d` becomes `track.endedAtEpochMillis.let { it == null || it >= d }`. Same truth table (a `null` receiver still short-circuits to true;
`it` is read once). It is the only test-file change in the branch (`git diff --stat`), no assertion is touched, no test removed:
7,682 rows in baseline and move (report section 16.2; I did not re-download the artifacts, I read the job conclusions and the
report only). The test edit is forced by a cross-module smart-cast rule, not a weakening.

**N5. Stability configuration (`app/compose-stability-shared.conf`).** 29 entries, matching the 29 `$stable = 0` classes of report
section 5. I checked each listed class's fields in the moved source: every one holds only `Double`/`Float`/`Long`/`Int`/`Boolean`/`String`,
enums, other listed classes, or (for `RecordingHalts`) a private `MutableStateFlow` and a `StateFlow`, none holds `List`/`Map`/`Set`/arrays or
an interface-typed field. The six that read `8` (`Track` has `List<TrackPoint>`; `JoinedTrackRoute` has `List<Int>`; `Alert`, `SundownAlertDetail`
(holds the `WalkBack` interface), `LiveHeight` and `LiveHeight.Kept` (`var`s)) are absent. So nothing unstable is declared stable, and the file
only restores the status quo that the compiler had computed in `:app`. Enums, interfaces and `fun interface`s are not listed, which is the
status quo too. Notes: (a) `RecordingHalts` and `LocationSampler` read stable only through the compiler's own inference of the old module; the
file now makes that a promise, so a later `var` or `List` added to either would not turn them unstable in `:app` (a maintenance trap; the
file's header comment says "never list a class that was unstable" but nothing checks the converse); (b) the nested entries
(`WalkBack.About`, `SeaLevelHeight.Known`, `ShownHeight.Known`, ...) use dotted nested names; I found no `:app` field or parameter typed by any of them
(`grep`), so whether the compiler honours that spelling is untested, harmlessly; (c) 10 `:app` classes still read unstable (accepted by the owner,
RECORD -2248).

**N6. 19 "byte-identical" files.** Compared blob hashes of `origin/pre-main:<old path>` and `origin/shared-leaves:<new path>` for the 19 listed
(9 domain files + 10 model files): 19 of 19 equal. The five edited ones' full diffs are above and match section 3 of the report: `AlertDelivery.kt`
one line; `BarometricHeight.kt` `internal` removed from `barometricHeights`; `CurrentTimeProvider.kt` the `object` removed (moved verbatim into new
`app/.../domain/SystemCurrentTimeProvider.kt`, same package); `GeoDistance.kt`; `TrackSelfJoin.kt` (heap, import, two `internal` removed).
`:shared` metadata compile also shows no other JVM-only use remains (and my grep for `java.`, `android.`, `Synchronized`, `Locale`, `format(` in the moved sources finds none in code).

**N7. The metadata step.** `ci.yml` (+6 lines) runs `./gradlew --stacktrace :shared:compileCommonMainKotlinMetadata` in the build job, after
`assembleDebug`. Move run 47111528610 job 144304539343: log shows `> Task :shared:compileCommonMainKotlinMetadata`, `BUILD SUCCESSFUL in 4s`, `3 actionable tasks:
3 executed`. Control run 47111770862 (branch `shared-leaves-metadata-control`; its only code change is a `System.currentTimeMillis()` line in `CurrentTimeProvider.kt`):
job 144272116013 `Build, test, publish APK` concluded `failure`, the other seven jobs success. So the step compiles commonMain against the common stdlib and
fails on a JVM-only call that the JVM compile accepts. Limits: it is a metadata compile only; it does not compile the iOS klibs (Kotlin/Native
refusals, e.g. test names, platform maths) and runs once, in the build job.

**N8. CI evidence quality.** Move run is attempt 4 of 4: attempts 1-3 failed in dependency or plugin resolution (HTTP 429 from Maven Central;
"Plugin [id: 'org.jetbrains.kotlin.android', version: '2.4.21'] was not found"), rerun "failed jobs only". The final green jobs therefore come from
attempts 2 and 4 (`gh api .../runs/47111528610/jobs` lists attempt 4 for all eight). Not a defect of the branch, but the recurring plugin-not-found
is unexplained and the report says so. Baseline 47111626441 is on a throwaway branch at 66293fa4e (docs-only on top of pre-main), success on attempt 2.
Planted run 47111760450 (`shared-leaves-revert` e77d2e683): failure; its diff from the move is two one-line plants (`GeoDistance.kt` `* 1.001`,
`TrackSelfJoin.kt` `joinsOnRoute += 2`), as described. The head `shared-leaves` was not itself run at 045bf5850; its code equals the run's.

**N9. Merge with `ci-cache`.** `git merge-tree --write-tree origin/shared-leaves origin/ci-cache` is clean (tree e4fac08931855a9f6069fa92b81e6fb5385b5353); the merged
`ci.yml` still contains the new step once (line 183) after the first `assembleDebug` (line 177). `ci-cache` restructures the file (+205 lines), so re-run CI after merging.
`shared-leaves` has `pre-main` (3d763ef31) as its merge base: pre-main has not moved, so no conflict with it. `origin/main` (137b142) is behind `pre-main`.

**N10. Smaller things in the report.** Cross-module smart-cast loss is real and appears three times (test line, `isOwnMarkerOf` in `ShortRecording.kt:33`, two
`!!` warnings gone); only the first was edited, the other two are same-result mechanism changes, as the report says. The `TrackExportList` lambda
that lost a skip path (report 16.5) is unexplained. `RingerMode` etc. enum stability is assumed from the compiler, not tested.

## What I ran

- `git diff -M`, blob-hash comparison of the 19, `git merge-tree` against `shared-database` and `ci-cache`.
- Java programs (scratch, not committed): toRadians/toDegrees raw-bit comparison (20M), PriorityQueue vs the transcribed heap (3.6M polls), floorDiv.
- `gh api` for runs 47111626441, 47111528610, 47111760450, 47111770862, their jobs and the logs of jobs 144304539343 and 144272116013.
- A mutation of the heap's sift-up (`>= 0` to `> 0`) on a scratch worktree, against the committed unit tests (S1: tests stayed green).

## What I did not do

Not run on a device; did not rebuild the Compose reports (the stability finding rests on reading the fields and the report's measurement); did not
compile for iOS.
