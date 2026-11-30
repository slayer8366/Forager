# Dispatch 2026-11-30-06: Sorrel's review of the shared module and its first piece

For Sorrel Tally, the independent reviewer. A fresh session, on Fable; the coder was on Opus. Read `CLAUDE.md` and
`docs/process/reviewer-profile.md` on `pre-main` first. CLAUDE.md governs, including its rule on the Restricted
Object. Read-only for code: you change no file except your own report.

## What is under review

Dispatch `prompts/preserved/2026-11-30-05-shared-module-first-piece.md`, intent RECORD -2216, outcome RECORD -2218
(branch `records-after-173`). Branch `shared-soil-moisture` at bc99ea373, stacked on `kotlin-2-4-21` at 94f219410;
pre-main f29db48a2. If any moved, stop. Runs: 46505100149 (the move, all three attempts), 46505126037 (the planted
change, on `shared-soil-moisture-revert` a82598b7c), baseline 46473294310. The coder's report is
`docs/audits/2026-11-30-shared-module-first-piece.md` on the branch.

The owner's words: "Keep going on the port and cascade the branches so we can cleanly merge"; "Start it now,
stacked"; the module lives "In Forager (Recommended)"; the first piece is "SoilMoistureScale (Recommended)". You
merge nothing.

## Questions, in order

1. **The diff.** Against `kotlin-2-4-21`: is it the new module, two build-file edits, the renamed file with no
   content change, and the report? No test, workflow, catalog or other source change?
2. **Could the comparison have failed, and did the tests run on the moved code?** Recompute the per-test-case
   comparison with your own code. Read attempts 1 and 2 of the run: were the two failures outside errors, as the
   coder says, or could either be an effect of the change (a plugin that failed to resolve in the lint job is
   worth a hard look)? Does the planted run fail for the reason claimed, on a build that compiled?
3. **The module's build file.** The plugin is applied with no version. Is the coder's reasoning right, and is
   there a way this compiles `:shared` with a compiler other than the catalog's without any error? What happens
   on a machine that can build the iOS targets (a Mac): does anything in Forager's build change for an Android
   developer there?
4. **The lost `$stable` field.** The moved class is no longer compiled by the Compose compiler. For this file
   (an enum and an object) does that change how any composable recomposes? State the general rule for the files
   that follow, with the publisher's source: what happens to a data class passed to a composable once it lives
   in a module without the Compose compiler, and what are the publisher's stated remedies? This shapes every
   later move, so mark each statement read, computed or inferred.
5. **Checks that stop seeing moved files.** The coder found `NoDropDownChevronsTest` scans only `app/src/main`.
   Which other tests, lint rules, scripts or CI steps read source by path under `app/src` and would silently
   stop covering a file once it moves to `shared/`? List them with file and line. This is a census: say what you
   searched and what you did not.
6. **What ships.** Recompute the APK comparison against the baseline's by your own route. Are the two classes
   present with the same instructions, and is everything else explained?
7. **The report.** Any claim the logs or tree do not support.

## Report

`docs/audits/2026-11-30-shared-module-review.md` on branch `shared-soil-moisture`. Mechanism prediction first,
committed and pushed before you download anything; scored at the end. Verdict: blocking, should-fix, notes. End
with one line: does the evidence support merging this branch into pre-main after `kotlin-2-4-21`, on the owner's
word, and with what caveats stated to the owner?

## Rules

- Your own clone. No pull request, no merge, no force push, rebase, amend or reset. Do not start or rerun CI;
  `gh api` reads only.
- Do not edit `RECORD.md`, `docs/audits/README.md` or any file but your report.
- Every commit ends with exactly `Co-Authored-By: Claude <noreply@anthropic.com>`; no model name, no session link.
- No coordinates in anything committed. Push after each section; the container restarts.
- Do not publish anything outside the repository: no artifact, no page, no upload.
- Every claim names a file and line, a run and job, or a source, or is marked unverified.
