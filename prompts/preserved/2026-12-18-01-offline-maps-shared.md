# Dispatch 2026-12-18-01: the offline maps' logic into `:shared`, for the iPhone's offline maps

For a Forager coder. Read `CLAUDE.md` (skip the section its own text names as restricted; never read, quote or name it) and
`.claude/skills/modular-code/SKILL.md` first. Intent: RECORD -2327; Forager-iOS RECORD -390, -392.

## The owner's words (Forager-iOS -390, 2026-12-17)
- "Use a placeholder for now and keep going": the iPhone builds offline maps for its first release now; the tile server's address
  stays the owner's, given later.
- "Map tiles only (Recommended)": the first release downloads map tiles only; trail routes per area, the drop-off map copy and
  the Trail Map detail check come later. Nothing about them moves in this piece.
- Area ids (Forager-iOS, 2026-12-18): "Read it carefully (Recommended)": `offline_regions.id` keeps its meaning on both phones,
  MapLibre's own region id (the two-way backup contract, Forager-iOS -245).

## What exists (check, do not trust)
In `:app`: `domain/OfflineMapRepository.kt` (the interface and its summary type; a comment names the tile server: that comment
does not move), `domain/EstimateOfflineTileCount.kt`, `domain/OfflineTileBudget.kt`, `domain/OfflineRegionStaleness.kt`
(`TimeUnit`), the download pause rule, the route-area helper, `map/MapLibreOfflineRegionMetadata.kt` (`java.util.Properties`),
`map/OfflineRegionReconciliation.kt`. The `offline_regions` table and its migrations are already in `:shared`. The iPhone's
planner's pre-build reading is on the rig at `~/Zynergy/Labs/notes/ios-prebuild/2026-12-17-offline-maps.md` (not in any
repository; read it, do not copy it).

## Branch
`shared-offline-maps` from `origin/pre-main` (ac0f1843c or later).

## Build, as the earlier moves
Pre-build report first (`docs/audits/2026-12-18-shared-offline-maps.md`): each file above, every platform dependency and how
it is left behind an interface, which of Android's tests move to common tests and which stay; the metadata encoding: the
common code must read every byte string Android has already written into packs on phones (shown by golden inputs from
today's encoder, committed) and Android must write the same bytes as today. Commit the report before staging renames;
renames apart from edits; E1/E2/E3, verifiers, `$stable`, metadata/androidTest compiles; planted controls on a `-revert`
branch (at least: the estimate off by one zoom; reconciliation deleting a download in progress; the metadata reader
dropping a key); CI green; the new `HEAD:shared`. Stop and report if Android's behaviour or stored bytes would change at all.
Never write the tile server's address, or any part of it, into anything committed. Local Gradle: JDK at
`~/Zynergy/Labs/Android/jdk`; always `--max-workers=8`; `--no-daemon`.

## Rules
As dispatch 2026-12-03-01. Commit with `git -c user.name=slayer8366 -c user.email=5448109+slayer8366@users.noreply.github.com`.
If a commit or push is refused by a permission check, stop and report. No PR, no merge.
