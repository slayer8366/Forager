# Dispatch 2026-12-04-04: step 1's F, the way back along the walked track into `:shared`: a pre-build report first

For Hazel Cairnwright, coder. Read `CLAUDE.md` and `.claude/skills/modular-code/SKILL.md` on `pre-main` first. Intent:
RECORD -2278; the owner's word: RECORD -2276.

## The owner's word
Asked what runs next (2026-12-04): **"F: the way back"** among four chosen.

## Scope (research R-1 section 1.4, layers 7 and 8; check, do not trust)
`ClimbAllowance`, `ComputeTrackStatisticsUseCase`, `PathHome`, `RouteLine`, `TrackHeights` (a reference cycle; R-1 says they
move together), `ReturnWalkingTime`, `RouteHome`, and what else the walked-track way back needs, now that `ReturnWatch`,
`TrackSelfJoin` and the repositories are in `:shared` (`pre-main` d3149e27e). The trail way home stays in `:app` (the
owner's "Walked track first").

## Branch
`shared-way-back` from `origin/pre-main` (d3149e27e or later).

## Step 1: pre-build report, pushed first
`docs/audits/2026-12-04-shared-way-back.md`: the closure, measured one compile at a time as for E; JVM-only uses;
`internal` names; cross-module smart casts; `$stable` and the stability file; the tests that exercise each file; the
replayed-walk check R-1 proposes (one stored walk giving the same route on both platforms, a fixture without positions in
the repository's text); your mechanism prediction; the four disclosures. Stop after it if anything needs the owner;
otherwise go on to the move and the evidence as the earlier pieces (E1, E2 with named reds in `PathHome` and `RouteHome`,
E3, verifiers, `$stable`, the metadata and androidTest steps), and the pin.

## Rules
As dispatch 2026-12-04-01. Commit with `git -c user.name=slayer8366 -c user.email=5448109+slayer8366@users.noreply.github.com`.
If a commit or push is refused by a permission check, stop and report.
