package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.Region
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The tile budget's one rule on both phones (dispatch 2026-12-21-01; the owner, 2026-12-21: "It should never be passed by
 * any means."). Areas within 0.01 of 0,0 (the owner's convention for test points); their estimates at zooms 10 to 15, from
 * an independent slippy-map count: A and C 2156, B 2299, D (1 km) 26.
 */
class OfflineDownloadGateCommonTest {

    private fun summary(id: Long, region: Region, downloaded: Boolean = true) = OfflineRegionSummary(
        id = id, name = "Area $id", region = region,
        minZoom = OfflineMapRepository.MIN_ZOOM, maxZoom = OfflineMapRepository.MAX_ZOOM,
        tileCount = 0, sizeBytes = 0L, createdAtEpochMillis = 0L, isDownloaded = downloaded,
    )

    private val a = summary(1, Region(0.003, -0.002, 24))
    private val b = summary(2, Region(-0.006, 0.007, 24))
    private val c = Region(0.001, 0.002, 24)
    private val d = Region(0.002, 0.001, 1)

    @Test
    fun aRunningDownloadRefusesBeforeAnythingElse() {
        assertEquals(OfflineDownloadDecision.DownloadRunning, decideOfflineDownload(true, null, d))
        assertEquals(OfflineDownloadDecision.DownloadRunning, decideOfflineDownload(true, OfflineBudgetRead(emptyList(), 0L), d))
    }

    @Test
    fun aListThatCannotBeReadRefuses() {
        assertEquals(OfflineDownloadDecision.ListUnreadable, decideOfflineDownload(false, null, d))
    }

    @Test
    fun anAreaThatFitsIsAllowed() {
        assertEquals(OfflineDownloadDecision.Allowed, decideOfflineDownload(false, OfflineBudgetRead(listOf(a), 0L), c))
        assertEquals(OfflineDownloadDecision.Allowed, decideOfflineDownload(false, OfflineBudgetRead(emptyList(), 0L), c))
    }

    @Test
    fun anAreaOverWhatIsLeftIsRefusedWithItsFigures() {
        assertEquals(OfflineDownloadDecision.OverBudget(2156, 1545L), decideOfflineDownload(false, OfflineBudgetRead(listOf(a, b), 0L), c))
    }

    @Test
    fun theKeptRegionsTilesCountToo() {
        assertEquals(OfflineDownloadDecision.OverBudget(2156, 1844L), decideOfflineDownload(false, OfflineBudgetRead(listOf(a), 2_000L), c))
        assertEquals(3_844L, remainingOfflineTileBudget(listOf(a), 0L))
        assertEquals(1_844L, remainingOfflineTileBudget(listOf(a), 2_000L))
    }

    @Test
    fun anAreaExactlyFillingWhatIsLeftIsAllowedAndOneTileMoreIsNot() {
        val kept = OfflineMapRepository.TILE_COUNT_LIMIT - 26L
        assertEquals(OfflineDownloadDecision.Allowed, decideOfflineDownload(false, OfflineBudgetRead(emptyList(), kept), d))
        assertEquals(OfflineDownloadDecision.OverBudget(26, 25L), decideOfflineDownload(false, OfflineBudgetRead(emptyList(), kept + 1), d))
    }

    @Test
    fun aRestoredRowNotDownloadedHereCostsNothing() {
        assertEquals(6_000L - 2_156L, remainingOfflineTileBudget(listOf(a, summary(3, Region(-0.006, 0.007, 24), downloaded = false)), 0L))
    }
}
