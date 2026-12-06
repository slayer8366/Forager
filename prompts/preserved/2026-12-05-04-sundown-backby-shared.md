# Dispatch 2026-12-05-04: step 2's watches into `:shared`: the end-of-day line (sundown) and Back by

For a Forager coder. Read `CLAUDE.md` and `.claude/skills/modular-code/SKILL.md` first. Intent: RECORD -2301; Forager-iOS RECORD -317.

## The owner's words
- On the iOS off-track alert's open paths (Forager-iOS RECORD -317): **"With step 2, ordinary (Recommended)"**: the sundown and
  Back-by watches move to `:shared` with step 2 and post as ordinary notifications on iPhone; the release waits for both.
- "Use as many coders as you need and don't worry about session limits" (2026-12-05): this starts now.

## What exists (check, do not trust)
In `:app` at `pre-main` 5afcc07f8 or later: `domain/SundownWatch.kt`, `BackByWatch.kt`, `BackBy.kt`, `SundownLine.kt`,
`ComputeSundownCountdownUseCase.kt`, `DecideSundownAlertUseCase.kt`, `SundownPreferencesRepository.kt` (interface; its DataStore
implementation stays Android), `model/SundownCountdown.kt`, and `domain/wayhome/WayHomeWatch.kt`. Civil twilight is already in
`:shared` (Forager-iOS RECORD -246 onward). Find every dependency each needs; say which are Android-only and how each is left behind
(an interface the Android side implements, as earlier moves did).

## Branch
`shared-sundown-backby` from `origin/pre-main`.

## Build, as the earlier moves
Pre-build report first (`docs/audits/2026-12-05-shared-sundown-backby.md`: the files, what moves byte for byte and what must change,
what stays Android, the mechanism prediction with named reds; whether `WayHomeWatch` belongs in this move or later, with the reason);
commit it before staging any rename; renames committed apart from edits; `git diff --cached --stat` before every commit. E1/E2/E3,
the verifiers, the `$stable` measurement, the metadata and androidTest compile steps as before; a planted control on a throwaway
`-revert` branch red as predicted; CI green on the head; the new `git rev-parse HEAD:shared`. If a move would change behaviour or
needs a decision, stop and report.

## Rules
As dispatch 2026-12-04-04. If a commit or push is refused, stop and report. No PR, no merge.
