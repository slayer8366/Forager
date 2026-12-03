# Dispatch 2026-12-03-04: the database's entities and migrations into Forager's `:shared` on Room 3 (pre-build report first)

For a Forager coder session (Hazel Cairnwright's role, a second session in its own clone). Read `CLAUDE.md` on `pre-main`
first. Intent: RECORD -2246; the owner's word: RECORD -2244 and, for the shape, Forager-iOS RECORD -249 ("Shared Room,
probe first (Recommended)") and -261 ("Room 3.0 now").

## The aim
One source for both apps: the 18 entities, the 21 migrations and `ForagerDatabase` (and what Room needs to generate it)
in Forager's `shared/`, so the iOS app builds the same schema from the same files. Android behaviour and schema unchanged
(version 24, identity hash `e8c001f1a8a70ffbc9b34c7818d045c5`, `app/schemas/` reproduced byte for byte).

## What is known (check, do not trust)
- Room 3.0.3 is on `pre-main` (PR #520, 3d763ef31). Forager-iOS probes B and B2 compiled these entities and migrations
  in a `commonMain` with Room for `jvm` and `iosSimulatorArm64`, same hash, the 21 migrations validated
  (Forager-iOS `probe/b-schema-room3` e7e83eb; RECORD -260).
- **Unknown, and the first thing to settle:** Forager's `:shared` has a `jvm` target, not an Android one, and `:app`
  consumes the `jvm` variant. Whether Room's generated `jvm` code can serve the Android app (Room 3's Android runtime
  with `AndroidSQLiteDriver`, `createFromAsset`, the backup's `SQLiteConnection` use) is not established; it may need an
  Android target in `:shared`.
- DAOs: what moves with the entities, and what stays in `:app`.

## Step 1: pre-build report only, then stop
`docs/audits/2026-12-03-shared-database.md` on branch `shared-database` from `origin/pre-main`: the files that would move
and their dependencies; the target question answered by a throwaway experiment if needed (branch
`shared-database-probe`, never merged); the build changes each shape needs (Room and KSP in `:shared`, an Android target,
the schema export location); the shapes with their costs; the `$stable` effect on any class Compose holds; how
`app/schemas/` stays reproduced; your recommendation. Then stop and hand back: a build-file change of this size is the
owner's choice.

## Rules
As dispatch 2026-12-02-02. Your own clone. If a commit or push is refused, stop and report.
