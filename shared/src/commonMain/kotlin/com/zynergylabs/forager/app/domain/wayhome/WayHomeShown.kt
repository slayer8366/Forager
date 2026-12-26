package com.zynergylabs.forager.app.domain.wayhome

import com.zynergylabs.forager.app.domain.nextturn.RouteTurns

/**
 * What [WayHomeWatch] shows for [trackId]: the way home of [generation], or `null` [result] while the first one of a
 * return is still being worked out (the track is shown meanwhile, "as today"). [line] is [result]'s line when it is
 * along trails. [offTrail] is the quiet off-trail state along [line] (plan step 7 PR 3; RECORD -1631), [OffTrailState.ON]
 * with no line. [turns] are [line]'s junctions for the next turn (dispatch 2026-11-06-01, Amendment 1, H4, 2b-1), read
 * after the line is shown: `null` while they are being read, and with no line.
 */
data class WayHomeShown(
    val trackId: String,
    val generation: Long,
    val result: WayHomeResult?,
    val line: WayHomeLine? = null,
    val offTrail: OffTrailState = OffTrailState.ON,
    val turns: RouteTurns? = null,
)
