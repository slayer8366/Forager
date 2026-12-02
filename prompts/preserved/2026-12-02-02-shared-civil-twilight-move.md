# Dispatch 2026-12-02-02: the third shared piece, CivilTwilight with SunCrossing, the move

For Hazel Cairnwright, coder. Read `CLAUDE.md` on `pre-main` first; it governs, including its rule on the
Restricted Object, and `.claude/skills/modular-code/SKILL.md`. Intent: RECORD -2233 (branch `records-after-173`),
the owner's choices: RECORD -2232. Written by the port's planner, working both sides (Forager-iOS RECORD -221).

## The owner's word

Your pre-build report (`docs/audits/2026-12-02-shared-civil-twilight-prebuild.md`, 2a3af2940) was taken to the owner.
Asked what moves into `:shared` with CivilTwilight, the owner chose **"With SunCrossing (Recommended)"**: your option
(c1), `CivilTwilight.kt` and `SunCrossing.kt`, with the one `internal` keyword removed (rejected: "CivilTwilight alone",
"The whole sundown chain"). The other three answers govern the iOS half and are in RECORD -2232; none changes this one.

## Branch

Continue `shared-civil-twilight` from your report commit 2a3af2940 (on `pre-main` d4475197b). If `origin/pre-main` or
the branch moved, stop. It merges into `pre-main` only on the owner's word.

## Premises, to check in step 1 and not to trust (your own report's, re-read at your head)

1. `domain/CivilTwilight.kt` has `internal` at `:65` and no other `internal`; `domain/SunCrossing.kt` has no import and
   no `internal`; neither names a `:app` declaration in code.
2. No `:app` main file other than `SunCrossing.kt`, `ComputeSundownCountdownUseCase.kt` and `SundownLine.kt` calls
   `sunAltitudeDegrees`; no test is `internal`-dependent beyond `CivilTwilightTest` and `SunCrossingTest.kt:89`.
3. Both files use only `kotlin.math`, available in `commonMain` on `jvm`, `iosArm64` and `iosSimulatorArm64`.
4. The debug dex today holds a mangled `sunAltitudeDegrees$<suffix>`. Read it from the baseline APK; your report
   inferred it.

## Step 1: the mechanism prediction, appended to your report and pushed before the move

What the build will do, each check in step 3's expected result, and the reds you predict by name for the planted change
in step 3.5, written before you run anything. Each disclosure section as before.

## Step 2: the move

- `git mv` both files to `shared/src/commonMain/kotlin/com/zynergylabs/forager/app/domain/`, package unchanged.
- **One edit only:** delete the word `internal` (and the space after it) at `CivilTwilight.kt:65`. The KDoc at
  `:60`-`:63` is **not** edited; it will describe a keyword that is gone. Name it in your report as a follow-up, as
  `NavigationHud.kt:89` was. (The owner's option read "the one `internal` keyword removed"; rewording the comment is
  not in it. Planner's reading.)
- Nothing else changes: no build file, no test, no other source, no version, no workflow. If CI cannot go green without
  one, stop and report what it needs.

## Step 3: evidence (E1 to E3 of your report, plus what is specific to this shape)

Start CI by hand on the branch (`gh api -X POST repos/slayer8366/Forager/actions/workflows/ci.yml/dispatches -f
ref=shared-civil-twilight`). Baseline: a CI run at 2a3af2940 if one exists, else start one there before pushing the
move. Rerun an outside failure alone (the Kotlin Android plugin "was not found" at configuration, a 429); never push to
restart CI.

1. No `e:` line; `:app`'s and `:shared`'s jvm compile tasks run.
2. **E1:** the per-test-case list (task, class, name, outcome) from both unit-test tasks' XML equals the baseline's row
   for row, with a control shown to fail. Any difference is a stop.
3. **E3:** `CivilTwilight` and `SunCrossing` (and any synthetic classes of the two files) leave `:app`'s dex and join
   the dex holding `:shared`'s classes in the debug APK; dex file count unchanged; say how you established each.
4. **The name change:** the baseline dex's mangled method and the moved one's plain `sunAltitudeDegrees`, with the
   three callers' invoke instructions, read from both APKs.
5. **E2:** a throwaway branch `shared-civil-twilight-revert` from the move commit: one change in the body of
   `sunAltitudeDegrees` (not a `const`; your report's examples are the aberration term at `:81` or a minute in
   `trueSolarTime` at `:99`), its reds predicted by name in step 1, compile log read first, CI run on it. Never merged;
   leave it and name it. Confirm the real branch still holds the unedited body.
6. `verifyCreditsCoverEveryDependency` and `verifyNothingTestOnlyReachesTheApk` print "Verified" in both runs; lint and
   the other jobs green with equal counts; `kotlin-stdlib` unchanged.
7. What else the debug APK differs in, in plain words (a lost `$stable` field is not expected here: neither file
   declares a class Compose could hold; check, do not assume).

## Step 4: complete the report

Results against each prediction; **the commit the iOS side should pin** (the move commit CI ran on) and `git rev-parse
<commit>:shared`; what you could not verify; calls beyond this file. State plainly what this does not show: anything on
a phone; iOS compilation (the iOS repository's half, Forager-iOS RECORD -247).

## Rules

- Your own clone. No pull request. No merge into any branch. No force push, rebase, amend or reset; on a rejected push,
  fetch and merge with a message carrying the trailer.
- Never ignore, remove or loosen a test. Do not touch `RECORD.md`, `docs/audits/README.md`, `STATUS.md`.
- Every commit ends with exactly `Co-Authored-By: Claude <noreply@anthropic.com>`; no model name, no session link.
- No coordinates in anything committed. Commit and push after every step.
- Two failed attempts on one symptom: stop and report what you saw.
- Every claim names a file and line, a run and job, or a source, or is marked unverified.
