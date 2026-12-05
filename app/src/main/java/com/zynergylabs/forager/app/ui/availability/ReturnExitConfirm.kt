package com.zynergylabs.forager.app.ui.availability

/**
 * The navigation card's X and the lit Return ask "Exit navigation?" during the return (dispatch 2026-12-05-01; the owner:
 * "Option 1, but apply to Android also", RECORD -2288). The same [ExitNavigationPrompt] Back raises, through the same open flag,
 * so one prompt answers both; its "Exit" calls this control's own action, which during a return ends the return and leaves the
 * recording running.
 *
 * Only the return asks (the owner: "Return only (Recommended)", RECORD -2293): a waypoint or route navigation's X ends it at
 * once, as before, since it may run with no recording and its Back already ends it with no prompt (dispatch -502). While
 * "Arrived" is held the X closes at once (the owner: "No prompt (Recommended)", RECORD -2293): the return has already ended.
 * Outside those states the control is the Return button, and a tap starts a return as before.
 *
 * A plain function: the screen builds it after its Back handlers, which own the prompt's flag, and passes it on in place of
 * [this]; nothing before that point reads the control.
 */
internal fun WaypointNavigationActions.withReturnExitConfirm(
    isReturning: Boolean,
    isArrivalHeld: Boolean,
    isNavigatingToWaypoint: Boolean,
    raiseExitPrompt: () -> Unit,
): WaypointNavigationActions {
    if (!returnExitAsks(isReturning, isArrivalHeld, isNavigatingToWaypoint)) return this
    return WaypointNavigationActions(start = start, end = end, onNavigationControl = raiseExitPrompt)
}

/** Whether the X and the lit Return ask before ending: during a return only, not while "Arrived" is held, not for a waypoint. */
internal fun returnExitAsks(isReturning: Boolean, isArrivalHeld: Boolean, isNavigatingToWaypoint: Boolean): Boolean =
    false // PLANTED CONTROL (record-stop-confirm-revert): the return's X never asks. Never merge.
