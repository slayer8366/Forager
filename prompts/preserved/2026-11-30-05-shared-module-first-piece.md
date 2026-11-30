# Dispatch 2026-11-30-05: the shared module and its first piece, stacked on `kotlin-2-4-21`

For Hazel Cairnwright, coder. Read `CLAUDE.md` on `pre-main` first; it governs, including its rule on the
Restricted Object, and `.claude/skills/modular-code/SKILL.md`. Intent: RECORD -2216 (branch `records-after-173`).

## The owner's word

"Keep going on the port and cascade the branches so we can cleanly merge"; on the first shared piece, "Start it
now, stacked". Earlier: the module lives "In Forager (Recommended)"; the first piece is "SoilMoistureScale
(Recommended)". The planner's reading of "cascade": this branch is cut from the head of `kotlin-2-4-21` and merges
after it.

## Background you must read, and treat as premises, not facts

`docs/research/2026-11-29-sharing-proposal.md` in slayer8366/Forager-iOS, branch `ccr-8ee6e614-32enzt` (a local
clone is at `/home/user/Forager-iOS`; read with `git show origin/ccr-8ee6e614-32enzt:<path>`, change nothing
there). Parts 2, 4 and 6 and the findings F1, F2, F3. It was written against pre-main f29db48a2 and never ran
Forager's own tree: there was no Android SDK. Every claim in it about Forager's tree is to be checked here.

## Branch

`shared-soil-moisture`, cut from `origin/kotlin-2-4-21` at 94f219410. `origin/pre-main` is f29db48a2. If either
moved, stop. Push the branch at its base before any edit.

## Step 1: pre-build report, committed and pushed before any build file changes

`docs/audits/2026-11-30-shared-module-first-piece.md`, with:
- each premise below checked, with file and line;
- who calls `SoilMoistureScale` and `SoilMoistureLevel` in `main` and in tests (trace callers, do not assume);
- your mechanism prediction for the build and for each check in step 3;
- the four disclosure sections: confirmed against inferred; could not determine; premises that were wrong;
  decided beyond scope.

Premises:
1. `settings.gradle.kts` includes `:app` and `:brouter` only, and `:brouter` is a plain Kotlin/JVM module the app
   already depends on.
2. `app/src/main/java/com/zynergylabs/forager/app/domain/SoilMoistureScale.kt` has no import, no `internal`, and
   names no other project file.
3. Its test `domain/SoilMoistureScaleTest.kt` (3 tests) and `ui/availability/SeasonalChartModelsTest.kt` stay in
   `:app` and need no change.
4. CI's test command is `testDebugUnitTest testDebugUnitTestOlderSdks` and its summary reads XML only from
   `app/build/test-results/`.
5. An Android app can take a KMP module's `jvm` variant through a project dependency (Kotlin's attribute rule;
   shown for a published artifact and by simulation, not on this tree).
6. The Kotlin Multiplatform plugin at the catalog's existing `kotlin` version needs no new version entry.
7. On Linux, a KMP module that declares `iosArm64` and `iosSimulatorArm64` configures and builds its `jvm` target
   without downloading or running Kotlin/Native. If CI would start downloading a Kotlin/Native toolchain or the
   build time moves by more than a few minutes, report it; it is a finding, not a stop.

If a premise is wrong in a way that changes the work, stop after the report.

## Step 2: the move, as small commits

- A module `:shared` in `shared/`: Kotlin Multiplatform, targets `jvm` (JVM target 17), `iosArm64`,
  `iosSimulatorArm64`. No Android target. No dependency beyond the standard library.
- `SoilMoistureScale.kt` moves to `shared/src/commonMain/kotlin/com/zynergylabs/forager/app/domain/` with
  `git mv`, its content byte for byte unchanged, package unchanged.
- `:app` depends on `:shared`. Nothing else in `app/src` changes, and no test changes.
- No test is added to `:shared` in this dispatch (an iOS-side test of this file is the iOS repository's next
  step). Say so in the report: `:shared` has no tests of its own, and the file is tested through `:app`.
- No version is added or moved. A plugin alias that reuses `version.ref = "kotlin"` is not a new version.
- No workflow changes. If CI cannot go green without one, stop and report what it needs.

## Step 3: evidence (the proposal's part 6, Android half)

Start CI by hand: `gh api -X POST repos/slayer8366/Forager/actions/workflows/ci.yml/dispatches -f ref=shared-soil-moisture`.
A job failing on an outside error may be rerun alone; never push a commit to restart CI. The baseline is run
46473294310 (commit 535eb4462).

1. No `e:` line; the compile tasks of `:app` and of `:shared`'s `jvm` target print unsuffixed; nothing from a cache.
2. The per-test-case list (task, class, name, outcome) from the uploaded XML is identical to the baseline's:
   7679 cases. Include a control that shows your comparison can fail. Any difference is a stop.
3. The tests ran on the moved code: `SoilMoistureScale` and `SoilMoistureLevel` are absent from `:app`'s own
   compiled classes and present in `:shared`'s jar. CI uploads no build directory, so say how you established
   this, or that you could not without a workflow change.
4. Both classes are in the debug APK's dex in the baseline and in this run. The resolved `kotlin-stdlib` version
   is unchanged. `verifyCreditsCoverEveryDependency` and `verifyNothingTestOnlyReachesTheApk` print their
   "Verified" lines in both. Lint and the other jobs are green with equal counts.
5. A planted change: on a throwaway branch `shared-soil-moisture-revert` cut from your head, change one threshold
   in the moved file, push, start CI on it by hand, and show a named test red in `:app` on a build log with no
   compile error. That branch is never merged; leave it on the remote and name it in the report. Confirm your
   real branch still holds the unchanged file afterwards.
6. What the debug APK differs in from the baseline's, beyond the two classes' location, in plain words.

## Step 4: complete the report

Results against each prediction, what you could not verify, calls made beyond this file. State plainly what this
does not show: anything on a phone; iOS compilation of the module (not built here).

## Rules

- Your own clone (`/home/user/forager-hazel`). No pull request. No merge into any branch. No force push, rebase,
  amend or reset; on a rejected push, fetch and merge with a message that carries the trailer.
- Never ignore, remove or loosen a test. Do not touch `RECORD.md`, `docs/audits/README.md`, `STATUS.md`.
- Every commit ends with exactly `Co-Authored-By: Claude <noreply@anthropic.com>`; no model name, no session link.
- No coordinates in anything committed. Commit and push after every step; the container restarts.
- Two failed attempts on one symptom: stop and report what you saw.
- Every claim names a file and line, a run and job, or a source, or is marked unverified.
