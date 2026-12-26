package com.zynergylabs.forager.app.ui.log

// Cut out of `:app`'s ui/log/JournalScreenState.kt unchanged but for `internal` (piece F of dispatch 2026-12-26-02,
// docs/audits/2026-12-26-shared-journal-shell.md): the package is kept, so `:app` reads it as before.

/** Entries' two views (J2, T3; plan J3): the entries timeline, or the album of every photo grouped by day. */
enum class EntriesViewMode { TIMELINE, ALBUM }
