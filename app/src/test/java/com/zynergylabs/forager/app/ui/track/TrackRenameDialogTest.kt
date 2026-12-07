package com.zynergylabs.forager.app.ui.track

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextReplacement
import android.app.Application
import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.test.core.app.ApplicationProvider
import org.junit.Rule
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.robolectric.Shadows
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

    private val composeRule = createAndroidComposeRule<ComponentActivity>()

    /** Robolectric's package manager does not know the test's host activity until it is declared (as TrackDeleteTest does). */
    private val declareHostActivity = object : ExternalResource() {
        override fun before() {
            val app = ApplicationProvider.getApplicationContext<Application>()
            Shadows.shadowOf(app.packageManager).addActivityIfNotPresent(ComponentName(app, ComponentActivity::class.java))
        }
    }

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(declareHostActivity).around(composeRule)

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
