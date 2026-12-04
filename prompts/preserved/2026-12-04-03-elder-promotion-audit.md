# Dispatch 2026-12-04-03: Elder Ford, UX audit for the promotion of pre-main into main

For Elder Ford, Forager's UX auditor: a fresh session on a different model from the coders. Read `CLAUDE.md` and
`docs/process/qa-philosophy.md` on `pre-main` first; they govern, sections 3 to 5 above all. Intent: RECORD -2277; the
owner's word: RECORD -2276.

## The owner's word
Asked what runs next (2026-12-04): **"UX audit for promotion"** among four chosen. And earlier (RECORD -2264): "Pre-main
is also gated by an audit". The promotion itself is not yet asked for; this audit is its gate.

## The range
`origin/main` (137b1427c at writing) to `origin/pre-main` (d3149e27e or later; name the heads you fetch). About 167
commits. The last promotion audits: `prompts/preserved/2026-11-14-elder-promotion-audit.md` and its predecessors; carry
their open items by reference.

## What this range is (the planner's summary; confirm, do not trust)
Mostly the iOS port's groundwork, meant to change nothing a user sees on Android: Kotlin 2.4.21 and KSP 2.3.12; a `:shared`
module receiving domain code (SoilMoistureScale, NavigationWords, CivilTwilight and SunCrossing, the track models and
GeoDistance, the fix rule and off-track judge with two new iOS-only provider values, ReturnWatch behind an interface, the
database classes, the track and waypoint repositories); Room 2.8.4 to Room 3.0.3 (no schema change); CI changes (a
dependency cache, a metadata compile, an androidTest compile, a schema check). A phone upgrade check of 163efcecd passed
on an S22 with the owner's data and on an S26 Ultra from a fresh `main` install (RECORD -2274).

## What the report must cover
As section 4 of the QA philosophy: a mechanism prediction written before reading the diff; the baseline confirmed with git
and `gh` (heads, counts, CI on the exact commit); items for the owner (trust: crash, lost records, wrong position,
direction or time; asks nothing; finished), each with where, evidence, what the user meets, and why; the storage change
and its upgrade evidence (Room 3, `forager.db.lck`, the fungi asset copy); any behaviour a user could notice (Compose
recomposition from the classes that lost `$stable`; timing; the new `CORE_LOCATION` values never produced on Android);
known bugs shipped, added or fixed; documents and public text; what could not be checked, with "not seen on a phone" where
it applies. A verdict for the owner, who decides.

## Rules
Audit only: change nothing, push nothing, write no file in the repository. Hand the report back whole; the planner files
it. Every claim with a file and line, a run and job, or marked as not verified.
