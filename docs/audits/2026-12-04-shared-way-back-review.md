# Review: `shared-way-back` (pre-main d3149e27e to fb497aa6a), step 1's F

Independent review, from git, the code and CI logs, not from the builder's report. Dispatch 2026-12-04-04
(`origin/records-after-173:prompts/preserved/2026-12-04-04-shared-way-back.md`), RECORD -2276, -2278, -2280, -2282.

**Verdict: no blocking finding. Mergeable as built.** Three should-fix items (all test or process hygiene, none in the
moved code) and several notes follow.

## What I checked, and how

| Check | Result |
|---|---|
| Seven moves identical but for the named edits | Yes. `git diff` of each pre-move file (`app/src/main/java/...`) against its `:shared` commonMain copy at fb497aa6a: `ClimbAllowance`, `ComputeTrackStatisticsUseCase`, `ReturnWalkingTime`, `RouteHome`, `RouteLine` empty diff (R100). `PathHome`: one KDoc line (`[CompassTrustJudge]` to `` `:app`'s `CompassTrustJudge` ``). `TrackHeights`: the `heightProfileOf` KDoc link made plain, `internal` removed from `smoothedGpsHeights` plus a two-line KDoc sentence. Nothing else; no code token changed besides the visibility. |
| Conflicts with pre-main | None. Merge-base of the branch and `origin/pre-main` is pre-main's tip d3149e27e; `git merge-tree` of the two is clean. `origin/main` is 0 commits ahead of pre-main and also merges clean. |
| Tests not weakened | `git diff d3149e27e..fb497aa6a -- app/src/test` adds three files only (`WayBackReplayTest.kt`, `WayBackReplayWalk.kt`, the fixture); no existing test edited or deleted, no build file changed. |
| Stability lines | See finding N3. The seven names are right; nothing unstable is declared stable on the evidence available. |
| Compiles as common code | I ran `:shared:compileCommonMainKotlinMetadata` on a clean worktree of fb497aa6a: BUILD SUCCESSFUL. I also ran `:app:testDebugUnitTest --tests '*WayBackReplayTest' --tests '*BarometricHeightTest'` in-process: BUILD SUCCESSFUL (both the debug and `OlderSdks` tasks). |
| CI | Baseline 47398085917 (head 9ccd8cb26, `shared-way-back-baseline`): all jobs success (the debug-only guard job skipped by design). Move 47398090800 (head 46807420d): all success. Planted 47398095538 (head e9e501623, `shared-way-back-revert`): `Build, test, publish APK` failed with `7684 tests completed, 8 failed, 24 skipped` (job 145287059720, log line 3065). The eight reds are named at log lines 3041, 3044, 3047, 3050, 3053, 3056, 3059, 3062: `PathHomeTest` x2, `RouteHomeTest` x3, `SundownWatchWayHomeTest` x1, `WayBackReplayTest` x2. The Street-map job (145286982242) failed with the same eight (7654 tests; log line 2714). The plant diff against the move commit is exactly two lines (`PathHome.kt` `nextHopBand` leave rule; `RouteHome.kt` lookahead start), read with `git diff 46807420d origin/shared-way-back-revert`. Note the planted commit is on a different head than the move (the move's 46807420d, then two report commits), as the dispatch lists. |

## The replay (the part the dispatch asked to be hardest on)

**No positions in the fixture: confirmed.** The file (`app/src/test/resources/fixtures/way-back-replay/way-back-replay.tsv`)
has a four-line `#` header (seed, point count, FNV digest of the walk, column names) and 42 rows of 19 columns:
indices, counts, metres, bands, milliseconds, a speed, reason names. Nothing in it is a latitude, longitude, altitude,
pressure or time of a point. The generator's origin is `45.0, -122.0` (`WayBackReplayWalk.kt`, `START_LAT`, `START_LNG`),
round figures in the source, a made-up place with the walk built from the seed and whole micro-degree steps; the file
holds no number from which it could be recovered, and it is not recoverable from the metres either, because nothing
anchors the metres to a place (no column depends on the absolute latitude except through `GeoDistance`'s cosine scale, and
that is a ~1e-5 relative effect not stated on its own anywhere). The tolerant reader could argue a near-origin-latitude
inference from `trackMeters` and the step count, but the walk's origin is a published round number in the source in any
case. No finding.

**The comparison fails on a meaningful change: yes, with one caveat.** Evidence, from the CI planted run (log lines
3041 to 3062) and from the report's local single-plant controls (section 15, last control paragraph; I re-read them, and
re-ran the two replay tests green on the move):
- Plant P1 (hop band hysteresis, `PathHome.kt`): caught by `PathHomeTest` x2, `SundownWatchWayHomeTest`, and in the replay by
  the byte-equality test (`WayBackReplayTest.kt:37`) and the coverage test (`:66`, "between 20 and 25 m and still
  counted"). The builder reports the first design of the walk did not move any row under P1 and added the five-point
  lead moment so that it does (report section 15 and its closing line); that is the right correction and the fixture shows
  it: 13 rows with a hop in 17 to 27 m, 12 of them COUNTED including 21.46 and 21.62 m (kept by the leave rule), and one
  at 21.68 m NONE (the enter side).
- Plant P2 (lookahead from the stored point, `RouteHome.kt:179`): caught in the replay by the byte-equality test at line 6
  of the fixture and in `RouteHomeTest` x3.
- The tolerance test (`WayBackReplayTest.kt:81` to `:92`) accepts 0.9 mm, refuses 1.1 mm, a shortened route, a moved
  lookahead index and a flipped band.

**The replay exercises the decisions, not only arithmetic.** The fixture shows: the join (route lengths up to 81 nodes
against `joinsOnRoute` up to 27; routes that jump, for example `153,151,28,27...`, `201,171,170,...`), the hop band
carried between moments (NONE 26, COUNTED 14, FAR 2), the lookahead index varying (4, 5, 6, 7, 10, and -1 for the two
withheld), two `OFF_ROUTE` moments, two `FAR_FROM_TRACK` degrade rows, a measured climb allowance (up to 68,631 ms), and
`NO_MEASURED_PACE` against `PACE_FRESHLY_MEASURED`.

**Generator is common Kotlin and deterministic (read, plus metadata compile):** SplitMix64 over `ULong` with wrapping
`+`/`*`, `%` on `ULong`, no `kotlin.random.Random`, no `java.*`, no `String.format`; integer micro-degree and
decimetre accumulators; one `Int * 1e-6` multiplication per coordinate (IEEE, exact-rounded on every platform); the
digest hashes raw bits of the doubles/float, so a platform difference in the walk is caught before the comparison. Float
formatting never enters the comparison: `sameWithin` parses the cells with `toDouble()`/`toLong()`, so Kotlin/Native's
`Double.toString` spelling cannot cause a false red. The rest of the divergence is in `GeoDistance`'s trig and the
barometer's `pow`, which is what the replay exists to measure.

## Findings

### Blocking

None.

### Should fix

**S1. Commit 7ef7e75bb is mislabelled and does not build its own tests.** The commit is titled "The way-back report,
sections 15 and 16" and changes one report plus seven zero-line renames (`git show --stat -M 7ef7e75bb`: `ClimbAllowance.kt
| 0` and six more). It carries the moves without the `smoothedGpsHeights` visibility edit, so at that commit
`BarometricHeightTest` does not compile (the builder says so, report section 19, item at line 394 to 396). Disclosed,
but it is a bisect hazard on a branch that will land with its history. Either squash 7ef7e75bb into 46807420d (the
branch is unmerged; the baseline run's 9ccd8cb26 is unaffected) or, if history must stay, say so in the merge note. No
code effect at the tip.

**S2. The no-position test checks values, not shape, and is weaker than its name.** `WayBackReplayTest.kt:46` to `:52`
passes if no cell equals any of the 258 points' or the origin's latitude or longitude as `Double.toString` spells it.
A derived position (a value written to one fewer digit, an offset from the origin, a different representation) would
pass it. The column-name check (`:52`) is a name filter only. What actually keeps positions out is the column list in
`WayBackReplayWalk.COLUMNS`; a later column added by someone else is unchecked. Suggest also asserting every non-header
cell is either an integer, a boolean, an enum name or a `-1`-or-nonnegative number below, say, 10,000 with no value in
`[44, 46]` or `[-123, -121]` (the made-up place's degrees). Cheap, and it covers the "reconstructs a place" class
directly. The shipped file is clean (read: the largest cell is a milliseconds count, 469,715; the largest metre is 609).

**S3. `sameWithin`'s controls cover six of 19 columns.** The control test (`:81` to `:92`) shifts `trackMeters`, `route`,
`lookaheadIndex`, `hopBand` only. Nothing asserts that `walkingMillis`, `climbAllowanceMillis`, `speedMetersPerSecond`,
`degradeReasons`, `routeKind`, `aimsAtRouteEnd` or `routeHopBand` are refused when changed, nor that their derived
tolerances (the ms bounds) are tight. The iOS side will rely on all 19. A table-driven control, one wrong value per
column, takes ten lines.

### Notes

**N1. Cases the replay does not reach.** In the 42 rows `aimsAtRouteEnd` is always `false`; the only withheld route kind
is `OFF_ROUTE`; the track is barometric throughout, so `WayBackClimb.NoBarometer` and the zero allowance are never
compared; `climbMeters` is `0.0` for all but 7 rows (the way back is mostly descending). The dispatch asks for hysteresis,
joins and lookahead, and those are covered; these are the gaps for a later iOS comparison to know about. The report's
section 12 or 19 does not list them.

**N2. Only 42 moments.** The moment grid (every sixth point) means a divergence that appears for one point only (a tie
at the join's last bit) is sampled, not enumerated. The report's own note that nearly-equal routes could differ in
principle (section 8) stands; the fixture does not contain a deliberate near-tie, though section 8 recommended one.
Not a defect, a coverage limit.

**N3. Stability lines.** I could not re-measure `$stable` without a second full build of the base; I read the evidence and
the classes. The seven names added (`ComputeTrackStatisticsUseCase`, `ElevationHysteresis`, `ReturnWalkingTime.Withheld`,
`RouteHome.Withheld`, `RouteLine`, `WayBackClimb.Measured`, `WayBackClimb.NoBarometer`) match the report's section 6 list
of what read `0` in `:app`; the four that read `8` (`PathHome`, `ReturnWalkingTime.Estimate`, `RouteHome.Ahead`,
`RouteLinePart`) are correctly absent. By source: the Withheld and Measured classes hold only enums, doubles and a
nullable enum; `NoBarometer` is a data object; `ComputeTrackStatisticsUseCase` has only local `var`s inside its function
(no property), `ElevationHysteresis` is an object of constants. `RouteLine` holds three `List`s and it is declared
stable although a sibling that holds a `List` (`RouteLinePart`) reads `8`: that matches the measured base (`RouteLine`
was `0` in `:app`, section 6), so it is consistent with the file's rule ("only if it was stable"), but `RouteLine`'s
stability rests on the Compose compiler's own treatment of `List<RouteLinePart>`, not on an immutable type. If a later
compiler changes that treatment, `RouteLine` is the line that would have been wrong. Worth the file header's one-line
caveat; the section 6 text already says the three extra unstable `:app` classes (`AvailabilityScreenNavigation`,
`MapOverlayContent`, `RouteOnMap`) are an effect of this and rests on RECORD -2248; Q2 is correctly put to the owner.

**N4. Disclosed differences confirmed.** Facade class names (`*Kt`) differ only in debug names (section 18 item 4, read
and consistent with `git diff -M`). The five failures local to the builder's machine (sundown-line UI tests) are not
failures in CI (the move run is green; the planted run's 8 failures are exactly the plants' and the replay's, none of
them those five).

**N5. Commit hygiene.** All five commits carry author `slayer8366` and the trailer `Co-Authored-By: Claude
<noreply@anthropic.com>` (read for 7ef7e75bb; same pattern throughout). The branch holds 5 commits over pre-main; the
revert branch stays unmerged.

## Reproduce

```
git diff -M d3149e27e origin/shared-way-back -- app/src/main shared      # the moves and the named edits
git diff 46807420d origin/shared-way-back-revert                         # the two plants
gh api repos/slayer8366/Forager/actions/jobs/145287059720/logs | grep -nE 'FAILED|tests completed'
./gradlew :shared:compileCommonMainKotlinMetadata
./gradlew :app:testDebugUnitTest --tests '*WayBackReplayTest' --tests '*BarometricHeightTest'
```
