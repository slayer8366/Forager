package com.zynergylabs.forager.app.domain

/**
 * For test fakes only: [OfflineMapRepository.readForBudget] of a store that keeps no region unlisted, built on the fake's
 * own [OfflineMapRepository.listRegions], so a failed list read is a failed budget read. `readForBudget` has no default
 * (dispatch 2026-12-21-01, the planner's call); each fake says this in one line, and a real store counts its kept regions.
 */
internal suspend fun OfflineMapRepository.listedOnlyBudgetRead(): Result<OfflineBudgetRead> =
    listRegions().map { OfflineBudgetRead(it, keptUnlistedTiles = 0L) }
