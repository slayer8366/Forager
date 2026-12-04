package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.LatLng

/**
 * What [ReturnWatch] reads of the way home shown now: the trail part, the dotted part back along the walker's stray, and
 * whether the walker is heading back along that dotted part (dispatch 2026-12-04-01; the owner, RECORD -2267: "C: a small
 * interface (Recommended)").
 *
 * It is an interface so the watch can live in `:shared` without the trail way home, which stays in `:app` for now (the
 * owner, Forager-iOS RECORD -244: "Walked track first (Recommended)", trails later). `:app`'s `ShownTrail` implements it,
 * and `shownTrailOf` makes one from the way-home watch; an app with no trail way home passes nothing, and the watch then
 * judges the walked path alone. What each member means is `ShownTrail`'s, unchanged by this.
 */
interface ReturnTrail {
    /** The way home's own generation, so the watch keeps each trail part once. */
    val generation: Long

    /** The trail part, in walking order. */
    val points: List<LatLng>

    /** The dotted part from the walker's newest track point back to where they left the trail, in walking order. */
    val trackBack: List<LatLng>

    /** Whether the walker at [here] is heading back along [trackBack], toward home; false when there is no line to judge it on. */
    fun isHeadingBackAlong(here: LatLng): Boolean
}
