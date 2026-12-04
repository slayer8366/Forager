# Dispatch 2026-12-03-05: step 1's D, the fix rule and the off-track judge into `:shared`, with the iOS provider value

For Hazel Cairnwright, coder. Read `CLAUDE.md` on `pre-main` and `.claude/skills/modular-code/SKILL.md` first. Intent:
RECORD -2257; the owner's word: RECORD -2256 and Forager-iOS RECORD -249.

## The owner's words
- Step 1's next pieces (2026-12-03): **"D + G in parallel (Recommended)"**. This is D's Forager half; G is iOS-only.
- From Forager-iOS RECORD -249 (2026-12-02), verbatim: stored points **"Encode like Android (Recommended)"** (a fix that
  passes the accuracy threshold is stored with its timestamp rounded to whole seconds, one that fails keeps its
  milliseconds, so `NetworkProviderFix.kt:54` means the same on both apps); a passing iOS fix **"New provider value
  (Recommended)"** (a new value meaning Core Location, accuracy-gated, allowed to act; Android's GPS-only rule untouched);
  the threshold **"20 m (Recommended)"** (a starting value, one named constant).
- Forager-iOS RECORD -256: every simulated iOS fix carries milliseconds, so without the rounding every iOS point would read
  as a network fix.

## Scope (research R-1 section 1.4, layers 3 to 5; check, do not trust)
`FixProvider` (and the new value), `LocationTracker` (the interface and its fix types), `LiveFixGate`, `NavigationReadout`,
`OffTrackJudge`, `ComputeReturnToStartUseCase`, and the layer-3 files they need (`RecordTrackPointsUseCase`,
`EndTrackUseCase`, `StartTrackUseCase` with its `UUID`, `RecordingKeptTail`, `RouteLookahead`, `model/ReturnToStartInfo`).
Plus, new and shared: the rule an iOS adapter applies to a Core Location fix (accuracy at or under the threshold: the new
provider value and the timestamp rounded to whole seconds; over it: not allowed to act, milliseconds kept), as one function
with its tests. Android's behaviour and stored data unchanged: Android never produces the new value.

## Branch
`shared-fix-rule` from `origin/pre-main` (name it).

## Step 1: pre-build report, pushed before anything moves
`docs/audits/2026-12-03-shared-fix-rule.md`: every file's imports and JVM-only uses with file and line; `internal` names;
cross-module smart casts (three bit the leaves); Compose `$stable` effects and the stability file; where `FixProvider`'s
values are persisted or switched on (a new enum value can break an exhaustive `when`, a stored column, a backup); the new
value's name and how Android's code must treat it if it ever saw one (a backup restored from iOS); the iOS rule's function
and its tests; tests that exercise each moved file; your mechanism prediction; the four disclosures. If anything needs an
owner's choice (a schema or backup format change above all), stop after the report.

## Step 2 and 3
The move and the new function with only the edits the report names; evidence as the leaves (E1, E2 with named reds in
`OffTrackJudge` and in the new rule, E3, the verifiers, `$stable`, the metadata step); the pin for Forager-iOS.

## Rules
As dispatch 2026-12-03-03. If a commit or push is refused, stop and report.
