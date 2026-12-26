package com.zynergylabs.forager.app.ui.log

// Cut out of `:app`'s ui/log/JournalSwitch.kt unchanged but for `internal` (piece F of dispatch 2026-12-26-02,
// docs/audits/2026-12-26-shared-journal-shell.md): the package is kept, so `:app` reads it as before.

/**
 * Which of the Journal's two tabs is selected — Cartography (Journal Stage 2b's new authored entity)
 * or Records (Stage 1, gained a fourth Finds submenu in 2b). Used by [JournalTab]; `internal`, not
 * `private`, since [JournalScreenState] holds it; declared once here rather than in each file, since Kotlin does
 * not allow two files in the same package to each declare a file-private top-level type of the same
 * name.
 */
enum class JournalTopTab(
    /** The on-screen label on [JournalTab]'s Entries | Records switch (J2, T1): CARTOGRAPHY reads "Entries" (plan J1). */
    val switchLabel: String,
) {
    CARTOGRAPHY("Entries"),
    RECORDS("Records"),
}
