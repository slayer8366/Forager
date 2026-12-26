package com.zynergylabs.forager.app.domain.time

/**
 * The phone's clock in epoch milliseconds, the common default for the journal's use cases that today default to
 * `System::currentTimeMillis` (dispatch 2026-12-26-02; pieces B and C, the planner's ruling that B adds it alone).
 * On Android it is `System.currentTimeMillis()` itself.
 */
expect fun systemCurrentTimeMillis(): Long
