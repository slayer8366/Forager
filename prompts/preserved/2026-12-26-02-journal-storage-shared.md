# Dispatch 2026-12-26-02-journal-storage-shared: the journal's storage into `:shared`, for the iPhone's Journal (entries, finds, photos' records)

For a Forager coder. Read `CLAUDE.md` (skip the section its own text names as restricted; never read, quote or name it) and
`.claude/skills/modular-code/SKILL.md` first. Intent: see RECORD; Forager-iOS RECORD -408, -410.

## The owner's words (Forager-iOS, 2026-12-26, verbatim)
- "First release will be a finished port, so let's keep on with the features"; asked what that takes in: "Everything except the
  camera".
- On moving logic into `:shared` on the Android side, each move through Forager's own process and his merge word:
  "Yes, start them (Recommended)": "Forager coders begin with routing and the journal's storage, pre-build report first.
  Nothing merges into pre-main without your word."

## What moves
The platform-free part of the Journal's storage and rules: the repositories for journal entries, finds, cartography entries and
photos' records (rows and rules only; image files, the gallery and the camera stay on Android behind interfaces), their use
cases, and the list and filter rules of the Journal's shell (Entries | Records, the chips, the All list). The database, its
tables and all migrations are already in `:shared`. Say in the pre-build report what the iPhone already reads from these
tables (tracks, waypoints, offline regions, the delete path for cartography entries) so nothing is moved twice.
Android's behaviour, its words and its stored bytes do not change. Nothing Android-only goes into `:shared` (no
`android.*`, no `java.io.File` in common code; platform things stay behind interfaces, as the earlier moves left them).
The iPhone's planner's gap survey is on the rig at `~/Zynergy/Labs/notes/ios-prebuild/2026-12-26-port-gap.md` (not in any
repository; read its sections for this area, do not copy it).

## Branch
`shared-journal-storage` from `origin/pre-main` (88cea1aa5 or later).

## Build, as the earlier moves
Pre-build report first (`docs/audits/2026-12-26-shared-journal-storage.md`), committed on the branch, then STOP for the planner: each file that would move,
every platform dependency and how it is left behind an interface, which tests move to common tests and which stay, what
cannot move and why, the order of commits (renames apart from edits), the size of the move and whether it should be split
into smaller moves that merge one by one, and anything the dispatch says that the code contradicts. After the planner's
answer: renames apart from edits; E1/E2/E3, verifiers, `$stable`, metadata/androidTest compiles; planted controls on a
`-revert` branch (at least: a filter chip that lets a wrong kind through; a delete that leaves a child row; a find saved without its entry); CI green; the new `HEAD:shared`. Stop and report if Android's behaviour or stored bytes would
change at all. Never write the tile server's address or the routing server's address, or any part of either, into
anything committed. Local Gradle: JDK at `~/Zynergy/Labs/Android/jdk`; always `--max-workers=8`; `--no-daemon`.

## Rules
As dispatch 2026-12-03-01. Commit with `git -c user.name=slayer8366 -c user.email=5448109+slayer8366@users.noreply.github.com`.
If a commit or push is refused by a permission check, stop and report. No PR, no merge.
