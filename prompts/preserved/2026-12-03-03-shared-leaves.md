# Dispatch 2026-12-03-03: step 1's leaves into `:shared` (track models, GeoDistance, the sampler, NetworkProviderFix, TrackRepository)

For Hazel Cairnwright, coder. Read `CLAUDE.md` on `pre-main` first, and `.claude/skills/modular-code/SKILL.md`. Intent:
RECORD -2245; the owner's word: RECORD -2244. Written by the port's planner, working both sides.

## The owner's word, 2026-12-03, verbatim
Asked which step 1 pieces start next: **"Leaves + shared database (Recommended)"**: two tracks in parallel, (C) the pure
leaves into `:shared` and the shared database (dispatch 2026-12-03-04, another session). This is (C).

## Scope (Forager-iOS research R-1, `docs/research/2026-12-02-step1-recording-way-back.md` section 1.4, on its branch
`research/step1-recording` 6e43f8b: layers 0 to 2; check every file and edit, do not trust)
- Layer 0: `model/LatLng`, `TrackPoint`, `TrackRecordingMode`, `GeoBoundingBox`, `Region`, `TrackStatistics`,
  `WaypointDesignation`; `AlertAudibility`, `PressureProvider`, `RecordingHalts`, `SeaLevelHeight`, `CurrentTimeProvider`.
- Layer 1: `model/Track`, `TrackPointRecord`, `Waypoint`; `GeoDistance`; `AlertDelivery`; `BarometricHeight`.
- Layer 2: `LocationSampler`, `NetworkProviderFix`, `TrackRepository`, `MovingPace`, `LiveHeight`, `TrackSelfJoin`.
The edits R-1 found: the system clock in `CurrentTimeProvider`; 18 `Math` calls to `kotlin.math` and two `internal` to
public in `GeoDistance`; `Math.floorDiv` in `AlertDelivery`; a priority queue in `TrackSelfJoin`. Anything else JVM-only
you find is named in the report before you change it.

**Known hazard (CivilTwilight's review, Forager-iOS RECORD -254, and -2229):** a class `:app`'s Compose code holds loses
its Compose `$stable` field when it moves to `:shared` (no Compose plugin there). `LatLng` is named in 500+ files. Measure
what loses `$stable`, say which composables take it, and propose how to keep it stable (for example a stability
configuration file in `:app`) before moving anything that loses it. That choice comes back to the planner if it needs a
build change.

## Branch
`shared-leaves` from `origin/pre-main` (3d763ef31 or later; name it). Merges on the owner's word.

## Step 1: pre-build report, pushed before any source moves
`docs/audits/2026-12-03-shared-leaves.md`: every file with its imports and its JVM-only uses, file and line; every edit
with the reason it does not change behaviour (for `Math` to `kotlin.math`: which functions, and whether results can
differ in the last bit; for the priority queue: the ordering it must keep, including ties); the `$stable` measurement;
the tests that exercise each file (by name, for the iOS copies later) and their JVM-only APIs and names Kotlin/Native
refuses; your mechanism prediction for step 3; the four disclosures. If the `$stable` question or anything else needs a
build change beyond adding sources, stop after the report.

## Step 2: the move
`git mv` into `shared/src/commonMain/kotlin/...`, packages unchanged; only the edits named in the report. No test moves.

## Step 3: evidence (as the earlier pieces)
E1 the per-case list equal to the baseline's with a control; E2 a planted change on `shared-leaves-revert` in
`GeoDistance` and one in `TrackSelfJoin`, reds named before the run; E3 the dex check; the verifiers; what else the APK
differs in.

## Rules
As dispatch 2026-12-02-02. If a commit or push is refused, stop and report.
