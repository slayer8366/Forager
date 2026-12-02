# Dispatch 2026-12-02-01: the third shared piece, CivilTwilight: pre-build report only, then stop

For Hazel Cairnwright, coder. Read `CLAUDE.md` on `pre-main` first; it governs, including its rule on the Restricted
Object. Intent: RECORD -2231 (branch `records-after-173`). Written by the port's planner, working both sides ("You work
both sides", Forager-iOS RECORD -221).

## The owner's word
Asked which part of the port comes next: "Third shared piece". Asked which file, with "CivilTwilight (Recommended)",
"ClimbAllowance" and "ForagingWeatherGuidance": **"CivilTwilight (Recommended)"**. The recommendation is the sharing
proposal's (Forager-iOS `docs/research/2026-11-29-sharing-proposal.md`, candidate 3): the first piece that would show
whether the sundown arithmetic agrees across platforms.

## Branch
`shared-civil-twilight`, cut from `origin/pre-main` at d4475197b (both earlier pieces merged). If it moved, stop. Push
the branch at its base before any commit. **This dispatch writes a report only: no move, no build file, no test change.**

## The pre-build report: `docs/audits/2026-12-02-shared-civil-twilight-prebuild.md`
Each claim with file and line, read, inferred or could not determine. Premises to check, not trust:
1. `domain/CivilTwilight.kt` (124 lines) imports `kotlin.math` acos, asin, cos, sin and tan only; `sunAltitudeDegrees`
   is `internal` (`:65`); the object names no other project file.
2. Its callers in `app/src/main`: `ComputeSundownCountdownUseCase.kt`, `SunCrossing.kt`, `SundownLine.kt` (by name
   match; trace each), and what each of those imports in turn.
3. Its tests: `CivilTwilightTest.kt` (uses `java.time`) and `SunCrossingTest.kt`; every other test that reaches it.

Then lay out, without choosing, the owner's options for **what moves**:
- (a) `CivilTwilight.kt` alone, with `sunAltitudeDegrees` made public (a visibility change, not byte-identical);
- (b) `CivilTwilight.kt` with its callers that can move unchanged, and what stays behind;
- (c) any other shape you find, with its cost.
For each: files moved, any edit (even one keyword), tests that stay in `:app`, and what the Android-side evidence would
be (the per-case CI comparison of the previous pieces, the planted change, the dex check).

And lay out, without choosing, the options for **comparing trig results across platforms** for the iOS side to use:
exact equality, a stated tolerance (in degrees or ulps, with how you'd justify the number), or comparing only derived
decisions (isNight, crossing times rounded as the app shows them). Name which assertions in the existing tests compare
floating results exactly today.

Also: the safety relevance (night mode, the sundown line and alerts read these values; say where), and the time each
option would take to build and check, as estimates.

## After the report
Commit and push the report on the branch, then stop and hand back. The planner takes the options to the owner.

## Rules
Your own clone. No PR, no merge, no force push. Never touch `RECORD.md`, the audit index or `STATUS.md`. Commits end with
exactly `Co-Authored-By: Claude <noreply@anthropic.com>`, author slayer8366 with the no-reply address. No coordinates in
anything committed (latitudes and longitudes in examples are coordinates: describe them in words). Two failed attempts
on one symptom: stop.
