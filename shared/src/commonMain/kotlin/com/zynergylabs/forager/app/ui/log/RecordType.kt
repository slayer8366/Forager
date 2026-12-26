package com.zynergylabs.forager.app.ui.log

// Cut out of `:app`'s ui/log/RecordTypeStyle.kt unchanged but for `internal` (piece F of dispatch 2026-12-26-02,
// docs/audits/2026-12-26-shared-journal-shell.md): the package is kept, so `:app` reads it as before.

/** The four kinds of record the Journal's Records destination holds. */
enum class RecordType { FINDS, TRACKS, WAYPOINTS, OFFLINE_MAPS }
