# Independent review: `shared-fix-rule` (pre-main 3ee68aaa5 to f1fad3fb2)

Reviewer, adversarial, from primary evidence: `git diff -M 3ee68aaa5 f1fad3fb2`, the code at f1fad3fb2, and CI logs read
through `gh api` (jobs 144732588716, 144735888489, 144747593960, 144747597216). No local build was run; the verdicts on
CI come from the logs. "read" = read in the diff or log; "inferred" = reasoning from what was read.

## Verdict

**No blocking findings.** Android behaviour is unchanged on every path I could find, the rule is correct at its edges
as written, the moved files are faithful, no test was weakened, the planted reds are real. Four should-fix items and
several notes below, none of which hold the pin.

## Blocking

None.

## Should-fix

**S1. The rule's tests live in `:app`, so the module the iOS repository pins does not run them.**
`app/src/test/java/.../domain/CoreLocationFixTest.kt` (read; `git diff --stat`: the only test change is this +222-line
file). `coreLocationFixTreatment` is in `shared/src/commonMain/.../CoreLocationFix.kt`. The file's own doc says the iOS
repository "can copy this class", so the iOS side pins a `shared` tree whose own build has no test for the rule. Not a
fault of this change alone (every moved file's tests stayed in `:app`, report section 7), but it is the one new rule the
iOS app depends on for correctness; a `commonTest` copy (or a decision recorded that the copy is iOS's job) should
exist before G consumes it.

**S2. Missing edge tests the code handles but nothing pins.** (read: the test class lists these cases only)
- `Float.POSITIVE_INFINITY` accuracy: the code sends it to `CORE_LOCATION_COARSE` (`> 20f`, not NaN, not negative), which
  is right (cannot act), but no test says so; a later `isFinite()` tidy-up would flip it silently.
- Negative / pre-epoch timestamps: `floorDiv(1_000L) * 1_000L` is correct (rounds toward minus infinity, never up;
  e.g. -1 gives -1000), and `isNetworkProviderTimestamp` (`% 1_000L != 0L`) reads -1000 as whole. No test. Low risk
  (an iOS date before 1970 is not a real fix) but it is the one place `floorDiv` versus `/` matters, and the plant P3
  does not exercise it.
- `-0f`: `-0f < 0f` is false in Kotlin for Float comparison operators on primitives, so `-0f` is a valid 0 m fix (read,
  IEEE semantics; inferred for Kotlin/Native, which follows the same). Fine, untested.

**S3. The Float parameter moves the 20 m boundary for the adapter.** `CoreLocationFix.kt` takes `Float`; Core Location
gives a `Double`. An adapter that does `accuracy.toFloat()` turns a Double of 20.000000001 into `20f` and lets it act;
the rule's doc says it "judges the number the rest of the app will see" (that is the intent and it is consistent with
`LiveFixGate`), but the iOS adapter must convert once, before the rule, and use the converted Float afterwards in the
`LocationFix.Update`. Worth a line in the iOS dispatch. Not a defect here.

**S4. Rounding down compresses the sampler's elapsed-time check by up to 1 s.** `LocationSampler.shouldAccept`
(`LocationSampler.kt:40`) compares `candidate.timestamp - lastAccepted.timestamp` against `mode.minIntervalMillis`.
With stored times floored per fix, two passing fixes 1.9 s apart can read 1 s or 2 s apart, and two within the same
wall second read 0 s apart. Android's GPS stamps are already whole seconds so it never sees this. Effect is bounded
(under one second on an interval that is seconds), and it is a consequence of the owner's "Encode like Android"
(RECORD -249), so it is not a code fault; the report does not mention it, and it should be stated in the iOS-facing
notes. Also `track_points` has no uniqueness on timestamp (`TrackPointEntity.kt:31-43`, id autoGenerate; ordering by
`timestampEpochMillis` only), so duplicate stored seconds are harmless to the store.

## Notes

**N1. Android cannot produce or persist the new values (verified).**
- Only constructor of a provider on Android is `AndroidLocationTracker.fixProviderOf` (`AndroidLocationTracker.kt:144-148`):
  `GPS`, `NETWORK`, `else -> UNKNOWN`. `grep` of `FixProvider.GPS|NETWORK|UNKNOWN` in `app/src/main` and `shared/src`
  finds only that function and the three-way `when` in `FixProvider.kt`. `coreLocationFixTreatment` has no caller in
  `app/src/main`.
- Every consumer goes through `mayAct` (LiveFixGate:82, OffTrackJudge:85, WayHomeOffTrail:67, WayHomeWatch:165,
  BackByWatch:129, SundownWatch:230, ReturnWatch:314, TrackRecordingLocationFixes:115). No consumer uses `name`, `ordinal`,
  `valueOf`, `entries`, or a `when` on the enum other than `disagreesWithTimestampRule`, which is the only exhaustive
  `when` and was updated (it would not compile otherwise, and CI compiled). For the three old values `mayAct` and the
  disagreement function return what they did.
- Not persisted: `TrackPointEntity` has no provider column; the provider is "never stored" (FixProvider doc, read) and
  `LocationFix.Update.toTrackPoint` drops it. So no schema, backup or exported GPX carries a `FixProvider`; the report's
  "no owner choice needed" holds.
- Backup restore of an iOS-made track on Android: the points carry whole-second timestamps for passing fixes (read as
  GPS by the timestamp rule, kept) and millisecond timestamps for coarse fixes (read as network, excluded as on any
  Android network point). No new value exists on the Android side to meet. The one blemish is already disclosed in the
  rule's doc: a coarse fix whose timestamp lands on a whole second is stored as GPS-looking and kept (probability
  about 1 in 1,000 by the same argument as the S22's 1 in 1,969).

**N2. Rule edge cases (read the code at `CoreLocationFix.kt:35-41`).**
- Exactly 20 m: `<= 20f` passes; P2 proves it bites. Float literal `20f` and the Float parameter: no Double/Float mixing
  inside the rule; `20f.nextUp()` is coarse (tested).
- NaN and negative: `null` first, so NaN never reaches the comparison (NaN `<=` is false and would have fallen to COARSE
  otherwise: the guard is necessary, and tested). `-Infinity` is `< 0f`, null (tested).
- A passing fix already on a whole second: floors to itself (tested). Rounding is idempotent.
- `Long` overflow: `floorDiv * 1000` cannot overflow for any epoch millis.
- A passing fix's age is never negative from the rounding (down only). Right call versus rounding to nearest.

**N3. COARSE paired with NETWORK in `disagreesWithTimestampRule` is right.** The function's contract is "what the
timestamp rule would say for a fix of this class": network-class means expects ms, so a coarse fix on a whole second is
the one case it flags, which is precisely the known blemish above and the right thing to log
(`ForagerFixRule`). Only Android's `RULE_LOG_TAG` log calls it (inferred; Android never has a COARSE value, so it is
inert there). The test `a fix the rule made never disagrees` skips the coarse-whole-second case on purpose and says so.

**N4. Moved files are faithful (read, `git diff -M`, stat and body).** Seven renames at 100 %: LocationTracker,
LiveFixGate, NavigationReadout, ComputeReturnToStartUseCase, RecordTrackPointsUseCase, RecordingKeptTail,
ReturnToStartInfo. Edited, each exactly as named: `OffTrackJudge` (`internal fun metersToPolyline` to public),
`RouteLookahead` (`internal fun lookaheadIndex` to public), `StartTrackUseCase` (two defaults and the `java.util.UUID`
import removed), `EndTrackUseCase` (clock default removed), `FixProvider` (two values, `mayAct`, the `when`, doc).
`AppContainer.kt:435,437` passes `SystemCurrentTimeProvider` and `{ java.util.UUID.randomUUID().toString() }`: same
values the defaults had. The other constructors of the two use cases (ten test sites, all named-argument
`currentTime =`, `idGenerator =`) already pass both, and no other main call site exists (grep). Making the two names
public widens `:shared`'s API surface; both are pure geometry helpers and are used from `:app` (`WayHomeOffTrail`), so
that is required, not creep.

**N5. Tests not weakened.** `git diff --stat 3ee68aaa5 f1fad3fb2 -- '*Test*'`: one file, +222, no deletions or
modifications elsewhere. The baseline run (47241101271 at deef91cb6; its diff against 3ee68aaa5 is the 342-line report
only, so its code is pre-main's) has 7,683 rows, the move 7,694; the report says every baseline row has the same outcome
and the only additions are the 11 new ones. I did not re-derive the per-case tables; I read the logs: baseline and
move build jobs `BUILD SUCCESSFUL`, no ` e: ` lines (0 each), the move job faster only because of cache (4m14s vs
6m16s, 16m29s vs 21m2s for the whole job).

**N6. The planted reds bite (read, run 47242291031).** `git diff 7e0ec11ec origin/shared-fix-rule-revert`: exactly three
edits in two files (`OffTrackJudge` `offReadings >= 1`; `CoreLocationFix` `<` and `+ 999L`). Build job 144747597216
log: `CoreLocationFixTest > a fix at exactly 20 m may act FAILED`, `... rounded down to its own second and never up
FAILED`, `OffTrackJudgeTest > three readings are needed, not only 15 s FAILED`, "7670 tests completed, 3 failed, 24
skipped". Street job 144747593960: the same three, "7640 tests completed, 3 failed". Each fails for the planted reason
and nothing else fails. Small wording slip in report section 13/15: P1 is described as "Red, one" but names two test
titles; the second title is the same test's assertion message, so the count of three is right. The Street job in
attempt 1 failed on a plugin-resolution outage and was rerun alone (report section 15; attempt 2); I read the rerun's
build job log, which has the failures, so the "inferred" in the report is in fact confirmed for that job.
One limit: P3's plant (`+ 999L`) is invisible on a whole-second input and on probe A (whole seconds after treatment), as
the report says; the test that catches it is the +1/+183/+500/+999 one. Fine.

**N7. Stability file lists nothing unstable (read plus the report's measurement).** The eight added classes are exactly
those the report measured with `$stable == 0` in `:app` before the move (section 6) and that "lose" it after;
the three that measured 8 (`KeptTail`, `OffTrackJudge`, `RecordTrackPointsUseCase`) are correctly left out. By reading:
`LocationFix.Update` is a data class of Double/Float?/Long/enum, `PermissionDenied` a data object, `OffTrackVerdict` two
Booleans, `ReturnToStartInfo` four `val` doubles, all stable by construction. The three use cases and
`RecordingKeptTail` hold interfaces, a lambda or a `MutableStateFlow` in `val`s: stable only because the Compose
compiler judged them so at `0` before the move (measured by the builder; I did not re-measure), and the file now
asserts it. They are not composable parameters in the 12 parameters the report lists, so the assertion costs nothing
visible. The file's header comment (`compose-stability-shared.conf:1-3`) still names only the leaves' six unstable
classes (disclosed by the builder); cosmetic.

**N8. No conflicts.** `git merge-tree --write-tree` of `shared-fix-rule` with `origin/pre-main` (3ee68aaa5 is its
merge base) and with `origin/main` (137b1427c) both merge cleanly, though `origin/main` also edits `AppContainer.kt` and
`compose-stability-shared.conf` (different regions). Older side branches touch `AppContainer` only.

**N9. Pre-main alignment.** Every run named in the dispatch exists with the SHA the report states (move 7e0ec11ec, planted
d022f1713, baseline deef91cb6); the pin (`7e0ec11ec`, `shared` tree 1c701b232) is the move commit, and the two later commits
change only docs (`git diff --stat` shows no `shared/` change after 7e0ec11ec in the report-only commits; the audit file
is the only other path). Not independently recomputed the tree hash.

## What this review did not do

No local build or test run; no iOS compile (the iOS repository's half); no on-device or iPhone check; did not re-measure
`$stable` or dex layout (report sections 6 and 15); the per-case E1 comparison was taken from the builder's script
output, only its totals and failure lines were re-read in the logs.
