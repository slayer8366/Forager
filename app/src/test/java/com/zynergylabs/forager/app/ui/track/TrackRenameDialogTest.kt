package com.zynergylabs.forager.app.ui.track

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextReplacement
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The rename prompt keeps what was typed across a rotation (CLAUDE.md, UX defaults: user-set state survives; dispatch
 * 2026-12-06-02, the coder's choice accepted in RECORD -2309).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TrackRenameDialogTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `typed text survives a rotation`() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent {
            TrackRenameDialog(currentName = "Ridge walk", startTime = "Oct 7, 2026, 2:14 PM", overMap = false, onSave = {}, onDismiss = {})
        }
        composeRule.onNodeWithTag(TRACK_RENAME_FIELD_TAG).performTextReplacement("Creek")

        restoration.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithTag(TRACK_RENAME_FIELD_TAG).assert(hasText("Creek"))
    }
}
