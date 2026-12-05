package com.zynergylabs.forager.app.ui.availability

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick

/**
 * Dispatch 2026-12-05-01 (RECORD -2288, -2293): a touch that reaches Stop while recording now raises the Stop sheet, and one that
 * reaches the X or the lit Return during a return raises "Exit navigation?". The routing tests written before that count a
 * touch by the callback it calls. After their touch they call this, which answers whichever was raised with its confirming
 * choice ("Stop recording", "Exit"), so the same callback is called once and their counts mean what they meant: the touch
 * reached that control. Neither can be raised by a touch anywhere else, so a stray touch still counts nothing. The confirming
 * choices themselves are tested by real touches in `StopRecordingConfirmTest` and `ExitNavigationConfirmTest`.
 */
internal fun ComposeTestRule.answerStopOrExitIfAsked() {
    waitForIdle()
    if (onAllNodes(hasTestTag(STOP_RECORDING_SHEET_TAG), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()) {
        onNodeWithTag(STOP_RECORDING_SHEET_STOP_TAG).performClick()
        waitForIdle()
    }
    if (onAllNodes(hasTestTag(EXIT_NAVIGATION_PROMPT_TAG), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()) {
        onNodeWithTag(EXIT_NAVIGATION_PROMPT_EXIT_TAG).performClick()
        waitForIdle()
    }
}
