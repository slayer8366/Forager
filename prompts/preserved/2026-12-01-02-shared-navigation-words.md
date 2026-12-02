# Dispatch 2026-12-01-02: the second shared piece, NavigationWords, stacked on `shared-soil-moisture`

For Hazel Cairnwright, coder. Read `CLAUDE.md` on `pre-main` first; it governs, including its rule on the
Restricted Object, and `.claude/skills/modular-code/SKILL.md`. Intent: RECORD -2226 (branch `records-after-173`).
Written by the port's planner, working both sides on the owner's word "You work both sides" (Forager-iOS RECORD -221).

## The owner's word

Asked which file is the second shared piece, with the options "NavigationWords (Recommended)", "CivilTwilight" and
"Logging interface": **"NavigationWords (Recommended)"** (2026-12-01). The recommendation is the sharing proposal's
(`docs/research/2026-11-29-sharing-proposal.md` in Forager-iOS, part 5: "candidate 1 first, as a pipe-cleaner;
candidate 2 next, in its own move"). Also in force: "Keep going on the port and cascade the branches so we can cleanly
merge". And on PR #517 (`shared-soil-moisture` into `pre-main`): asked whether it merges now or waits for dispatch
2026-12-01-01's B and C, the owner chose **"Wait for B and C (Recommended)"**. Nothing here merges anything.

## Branch

`shared-navigation-words`, cut from `origin/shared-soil-moisture` at efbe5bf52. `origin/pre-main` is d521afd2a. If
either moved, stop. Push the branch at its base before any edit. It merges after `shared-soil-moisture`, never before.

## Premises, to check in step 1 and not to trust

1. `app/src/main/java/com/zynergylabs/forager/app/domain/NavigationWords.kt` is 106 lines, package
   `com.zynergylabs.forager.app.domain`, one import (`kotlin.math.roundToInt`), no `internal`, and names no other
   project file except in KDoc (`[RouteHome]`, `[relativeBearingDegrees]`).
2. Its declarations: `TurnBand`, `TurnSide`, `Turn`, `turnFor`, `turnWords`, `turnDegrees`, `turnText`,
   `DistanceKind`, and private constants. 17 files in `app/src/main` use them (the navigation card and
   `domain/nextturn/`); none changes.
3. `domain/NavigationWordsTest.kt` holds 8 tests, JUnit 4, and stays in `:app` unchanged, as do the 23 other test files
   that name its declarations (10 with `@RunWith`).
4. `:shared` builds `jvm`, `iosArm64` and `iosSimulatorArm64` with the standard library only; `kotlin.math.roundToInt`
   is in the standard library on all three.
5. KDoc links to `:app` declarations from `:shared` compile (KDoc is not resolved by the compiler) and Dokka is not run.
   If anything resolves KDoc and warns or fails, report it; do not edit the comments.

## Step 1: pre-build report, committed and pushed before any build file changes

`docs/audits/2026-12-01-shared-navigation-words.md`: each premise with file and line; every caller and test traced, not
assumed; your mechanism prediction for the build and for each check in step 3; the four disclosure sections (confirmed
against inferred; could not determine; premises that were wrong; decided beyond scope). If a premise is wrong in a way
that changes the work, stop after the report.

## Step 2: the move

- `git mv` the file to `shared/src/commonMain/kotlin/com/zynergylabs/forager/app/domain/NavigationWords.kt`, content
  byte for byte unchanged, package unchanged.
- Nothing else changes: no build file (the module and the dependency exist), no test, no other source, no version, no
  workflow. If CI cannot go green without one of these, stop and report what it needs.

## Step 3: evidence

Start CI by hand (`gh api -X POST repos/slayer8366/Forager/actions/workflows/ci.yml/dispatches -f ref=shared-navigation-words`).
Rerun an outside failure alone; never push a commit to restart CI. The baseline is the CI run on efbe5bf52 if one
exists, else start one on the branch at its base before the move and use that.

1. No `e:` line; `:app`'s and `:shared`'s jvm compile tasks run, unsuffixed.
2. The per-test-case list (task, class, name, outcome) from the uploaded XML equals the baseline's, with a control
   showing the comparison can fail. Any difference is a stop.
3. `NavigationWordsKt`, `Turn`, `TurnBand`, `TurnSide` and `DistanceKind` are in `:shared`'s output and not in `:app`'s
   own classes, and in the debug APK's dex in both runs; say how you established each, or that you could not.
4. `verifyCreditsCoverEveryDependency` and `verifyNothingTestOnlyReachesTheApk` print their "Verified" lines in both.
   Lint and the other jobs green with equal counts. The resolved `kotlin-stdlib` unchanged.
5. A planted change on a throwaway branch `shared-navigation-words-revert` from your head: move one band edge by one
   degree in the moved file, start CI on it, and show a named `NavigationWordsTest` case red on a build with no compile
   error. Never merged; leave it on the remote and name it. Confirm the real branch still holds the unchanged file.
6. What the debug APK differs in from the baseline's, beyond the classes' location, in plain words.

## Step 4: complete the report

Results against each prediction; the head commit the iOS side should pin (the move commit, on which CI ran, and the
tree id of `shared/` there, `git rev-parse <commit>:shared`); what you could not verify; calls beyond this file. State
plainly what this does not show: anything on a phone; iOS compilation (the iOS repository's half).

## Rules

- Your own clone. No pull request. No merge into any branch. No force push, rebase, amend or reset; on a rejected push,
  fetch and merge with a message that carries the trailer.
- Never ignore, remove or loosen a test. Do not touch `RECORD.md`, `docs/audits/README.md`, `STATUS.md`.
- Every commit ends with exactly `Co-Authored-By: Claude <noreply@anthropic.com>`; no model name, no session link.
- No coordinates in anything committed. Commit and push after every step.
- Two failed attempts on one symptom: stop and report what you saw.
- Every claim names a file and line, a run and job, or a source, or is marked unverified.
