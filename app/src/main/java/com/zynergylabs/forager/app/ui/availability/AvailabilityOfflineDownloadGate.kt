package com.zynergylabs.forager.app.ui.availability

import com.zynergylabs.forager.app.domain.ErrorLog
import com.zynergylabs.forager.app.domain.OfflineBudgetRead
import com.zynergylabs.forager.app.domain.OfflineDownloadDecision
import com.zynergylabs.forager.app.domain.decideOfflineDownload
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.ui.availability.AvailabilityViewModel.Companion.TAG
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * The gate in front of both offline downloads, "Download Maps" and "Download again" (dispatch 2026-12-21-01; the owner,
 * 2026-12-21: "Option 1. Apply the same to Android. It should never be passed by any means."). The rule is `:shared`'s
 * [decideOfflineDownload], the iPhone's too; this class only does Android's part around it:
 * - a download already running refuses at once and is logged, with no words of its own (the planner's call: the button is
 *   already disabled; "Download again" is not, and is refused here);
 * - otherwise the download's opening `Downloading(0, 0)` is shown at once, as before, so nothing can be tapped twice, and
 *   the store is read **at this moment** ([readAndStore]), never the list held from before;
 * - a read that fails refuses: the read has logged "Couldn't read offline regions." and set the list's message, and the
 *   download's status says the same words, since the person tapped Download and must see it was refused (the planner's
 *   call);
 * - an area over what is left refuses with today's words ([withTileBudgetExceeded]); one that fits begins.
 * The ViewModel still decides which download is asked for and calls this; this class starts nothing on its own.
 */
internal class AvailabilityOfflineDownloadGate(
    private val currentState: () -> AvailabilityUiState,
    private val updateState: ((AvailabilityUiState) -> AvailabilityUiState) -> Unit,
    private val scope: () -> CoroutineScope,
    private val readAndStore: suspend () -> OfflineBudgetRead?,
    private val errorLog: ErrorLog,
) {

    /** Lets [candidate]'s download [begin] only if the gate allows it; see the class comment. */
    fun request(candidate: Region, begin: () -> Unit) {
        if (currentState().offlineDownloadStatus is OfflineMapStatus.Downloading) {
            decideOfflineDownload(downloadRunning = true, read = null, candidate = candidate)
            errorLog.w(TAG, "A download was asked for while one is running; refused.", DownloadRefused("a download is running"))
            return
        }
        updateState { it.copy(offlineDownloadStatus = OfflineMapStatus.Downloading(downloaded = 0, total = 0)) }
        scope().launch {
            when (val decision = decideOfflineDownload(downloadRunning = false, read = readAndStore(), candidate = candidate)) {
                OfflineDownloadDecision.Allowed -> begin()
                OfflineDownloadDecision.ListUnreadable -> updateState {
                    it.copy(offlineDownloadStatus = OfflineMapStatus.Failed(OFFLINE_REGIONS_UNREADABLE_MESSAGE))
                }
                is OfflineDownloadDecision.OverBudget -> updateState {
                    it.withTileBudgetExceeded(decision.estimatedTiles, decision.remainingBudget)
                }
                // Not reachable: the running check above returned. Logged, and the opening status is ended, if it ever is.
                OfflineDownloadDecision.DownloadRunning -> {
                    errorLog.w(TAG, "The download gate answered 'running' after its own check; refused.", DownloadRefused("running"))
                    updateState { it.copy(offlineDownloadStatus = OfflineMapStatus.Idle) }
                }
            }
        }
    }
}

/** What [ErrorLog] is handed when the gate refuses with no words: it takes a throwable, and this names the reason. */
private class DownloadRefused(reason: String) : Exception(reason)
