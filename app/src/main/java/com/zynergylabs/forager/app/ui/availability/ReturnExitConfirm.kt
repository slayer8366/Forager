package com.zynergylabs.forager.app.ui.availability

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.zynergylabs.forager.app.ui.map.WaypointNavigationOrigin

/**
 * The navigation card's X and the lit Return ask "Exit navigation?" during the return (dispatch 2026-12-05-01; the owner:
 * "Option 1, but apply to Android also", RECORD -2288), and so does starting a waypoint or trip navigation during the return
 * (the owner: "Ask 'Exit navigation?' too", RECORD -2296). The same [ExitNavigationPrompt] Back raises, through the same open
 * flag, so one prompt answers all three; [ReturnExitConfirm.onExit] is what its "Exit" does: start the waypoint that raised it,
 * which pauses the return as Navigate always has, or else the control's own action, which ends the return and leaves the
 * recording running.
 *
 * Only the return asks (the owner: "Return only (Recommended)", RECORD -2293): a waypoint or route navigation's X ends it at
 * once, and choosing another target while one runs starts it at once, since the return is then paused, not running. While
 * "Arrived" is held nothing asks (the owner: "No prompt (Recommended)", RECORD -2293): the return has already ended. Both
 * states can briefly overlap a running return's flag (the arrival hold starts one update before the flag drops; a waypoint start
 * pauses the return in another ViewModel), so both are checked, and each is pinned by its own test (review S1, RECORD -2296).
 *
 * The waypoint waiting on the prompt is forgotten whenever the prompt closes by any route, so a later Exit (Back's own prompt,
 * say) can never start a waypoint the walker kept away from. Every way the walker starts a navigation reaches [actions]'s
 * `start` (report section 15.1); the screen hands the wrapped actions on in its place.
 */
internal class ReturnExitConfirm(val actions: WaypointNavigationActions, val onExit: () -> Unit)

@Composable
internal fun returnExitConfirm(
    actions: WaypointNavigationActions,
    isReturning: Boolean,
    isArrivalHeld: Boolean,
    isNavigatingToWaypoint: Boolean,
    /** Whether the prompt is open now, by any route. */
    promptOpen: Boolean,
    raiseExitPrompt: () -> Unit,
    /** The return's own toggle: what "Exit" does when no waypoint is waiting (the X, the lit Return, Back). */
    onToggleReturning: () -> Unit,
): ReturnExitConfirm {
    var waiting by remember { mutableStateOf<WaypointNavigationOrigin?>(null) }
    LaunchedEffect(promptOpen) {
        if (!promptOpen) waiting = null
    }
    val onExit: () -> Unit = {
        val origin = waiting
        waiting = null
        if (origin != null) actions.start(origin) else onToggleReturning()
    }
    if (!returnExitAsks(isReturning, isArrivalHeld, isNavigatingToWaypoint)) return ReturnExitConfirm(actions, onExit)
    val asking = WaypointNavigationActions(
        start = actions.start, // PLANT P3 (record-stop-confirm-revert): a waypoint start does not ask. Never merge.
        end = actions.end,
        onNavigationControl = raiseExitPrompt,
    )
    return ReturnExitConfirm(asking, onExit)
}

/** Whether the X, the lit Return and a new waypoint ask first: during a return only, not while "Arrived" is held, not for a waypoint. */
internal fun returnExitAsks(isReturning: Boolean, isArrivalHeld: Boolean, isNavigatingToWaypoint: Boolean): Boolean =
    isReturning // PLANT P1 (record-stop-confirm-revert): S1's two clauses gone. Never merge.
