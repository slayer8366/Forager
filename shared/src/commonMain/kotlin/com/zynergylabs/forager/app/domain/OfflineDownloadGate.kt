package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.Region

/**
 * One read of the offline store for the tile budget (dispatch 2026-12-21-01): the regions it lists, and the tiles held by
 * regions it keeps on disk without listing them (see `reconcileOfflineRegionsForBudget`), which count against the budget
 * too.
 */
data class OfflineBudgetRead(val regions: List<OfflineRegionSummary>, val keptUnlistedTiles: Long)

/**
 * What is left of the tile budget ([OfflineMapRepository.TILE_COUNT_LIMIT]) after [regions], each by its own estimate
 * ([budgetTilesUsed]; the owner's "Keep the estimate (Recommended)", RECORD -1703 and -1678 standing), and [keptUnlistedTiles].
 * The gate and both of the picker's budget figures use this one function, so they cannot disagree.
 */
fun remainingOfflineTileBudget(regions: Collection<OfflineRegionSummary>, keptUnlistedTiles: Long): Long =
    OfflineMapRepository.TILE_COUNT_LIMIT - regions.budgetTilesUsed() - keptUnlistedTiles

/** Whether an offline download may start, decided by [decideOfflineDownload]. */
sealed interface OfflineDownloadDecision {
    /** It may start. */
    data object Allowed : OfflineDownloadDecision

    /** Another download is running: refused, and logged, with no words of its own (the planner's call). */
    data object DownloadRunning : OfflineDownloadDecision

    /** The store's list could not be read at this moment: refused (the owner: "Refuse the download (Recommended)"). */
    data object ListUnreadable : OfflineDownloadDecision

    /** The area's estimate is over what is left: refused with today's words. */
    data class OverBudget(val estimatedTiles: Int, val remainingBudget: Long) : OfflineDownloadDecision
}

/**
 * The tile budget's one rule, on both phones (dispatch 2026-12-21-01; the owner, 2026-12-21: "Option 1. Apply the same to
 * Android. It should never be passed by any means."). In order: a download already running refuses; a store that could not
 * be read at this moment ([read] `null`) refuses; otherwise [candidate]'s estimate ([estimateServedOfflineTileCount]) must
 * fit in [remainingOfflineTileBudget] of that read. The caller reads the store at the moment of the download, never a list
 * it held from before.
 */
fun decideOfflineDownload(downloadRunning: Boolean, read: OfflineBudgetRead?, candidate: Region): OfflineDownloadDecision {
    if (downloadRunning) return OfflineDownloadDecision.DownloadRunning
    if (read == null) return OfflineDownloadDecision.ListUnreadable
    val estimatedTiles = estimateServedOfflineTileCount(candidate)
    val remainingBudget = remainingOfflineTileBudget(read.regions, read.keptUnlistedTiles)
    return if (estimatedTiles > remainingBudget) {
        OfflineDownloadDecision.OverBudget(estimatedTiles, remainingBudget)
    } else {
        OfflineDownloadDecision.Allowed
    }
}
