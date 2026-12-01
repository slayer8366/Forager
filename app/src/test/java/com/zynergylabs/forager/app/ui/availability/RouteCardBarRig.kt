package com.zynergylabs.forager.app.ui.availability

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.zynergylabs.forager.app.domain.FixProvider
import com.zynergylabs.forager.app.domain.GeoDistance
import com.zynergylabs.forager.app.domain.LocationFix
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.PlannedTrip
import com.zynergylabs.forager.app.domain.model.Waypoint
import com.zynergylabs.forager.app.domain.route.PlottedRoute
import com.zynergylabs.forager.app.domain.route.RouteLeg
import com.zynergylabs.forager.app.ui.map.MAP_TYPE_PANEL_SCRIM_TAG
import com.zynergylabs.forager.app.ui.map.MAP_TYPE_PANEL_TAG
import com.zynergylabs.forager.app.ui.motion.LocalReduceMotion
import com.zynergylabs.forager.app.ui.route.ROUTE_CARD_HANDLE_TAG
import com.zynergylabs.forager.app.ui.route.ROUTE_CARD_SAVE_TAG
import com.zynergylabs.forager.app.ui.route.ROUTE_CARD_TAG
import com.zynergylabs.forager.app.ui.route.RoutePlottingControls
import com.zynergylabs.forager.app.ui.route.RoutePlottingViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue

/** Sunset at the rig's place reads 12:50 AM here, a two-digit hour; also CI's zone, which the rig's expectations were measured in. */
internal val ROUTE_CARD_TWO_DIGIT_HOUR_ZONE: java.time.ZoneId = java.time.ZoneId.of("UTC")

/** Sunset at the rig's place reads 4:50 PM here, a one-digit hour: the rig's place's own zone. */
internal val ROUTE_CARD_ONE_DIGIT_HOUR_ZONE: java.time.ZoneId = java.time.ZoneId.of("America/Los_Angeles")

/** [androidSundownClock]'s own formats, in [zone] instead of the machine's. */
private fun sundownClockIn(context: android.content.Context, zone: java.time.ZoneId): SundownClock {
    val timeZone = java.util.TimeZone.getTimeZone(zone)
    val full = android.text.format.DateFormat.getTimeFormat(context).also { it.timeZone = timeZone }
    val short = if (android.text.format.DateFormat.is24HourFormat(context)) full else java.text.SimpleDateFormat("h:mm", java.util.Locale.getDefault()).also { it.timeZone = timeZone }
    return object : SundownClock {
        override fun full(epochMillis: Long): String = full.format(java.util.Date(epochMillis))
        override fun short(epochMillis: Long): String = short.format(java.util.Date(epochMillis))
    }
}

internal const val BAR_RECORD = "control-pill-record"
internal const val BAR_RETURN = "control-pill-return-to-vehicle"
internal const val BAR_PILL = "control-pill"
internal const val BAR_ADD = "Plan a trip or log a find here"
internal const val BAR_RESTORE = "Show map controls"
internal const val BAR_MINIMIZE_TAG = "map-icon-bar-minimize-handle"

/** The landscape strip (AvailabilityMapControlsUi.kt's tag): the navigation card's natural width is its width (D32, D38). */
internal const val BAR_STRIP = "compass-elevation-strip"

/**
 * Five points across the upright pill's squares: its round ends are clipped to the shape, so a touch 10% in from a corner of the
 * square is outside it and lands on the column (Amendment 11's report). These stay inside what the pill draws.
 */
internal val ACROSS_ROUND = listOf(0.5f to 0.2f, 0.2f to 0.5f, 0.5f to 0.5f, 0.8f to 0.5f, 0.5f to 0.8f)

/**
 * The real Maps tab with a route card over it, recording, six waypoints to plot, for the rule of Amendments 14 and 15 (RECORD
 * -1928, -1929): the card fits beside the icon bar, and the bar, its height and its side never change for the card.
 */
internal class RouteCardBarRig(
    private val composeRule: RouteRule,
    names: List<String>? = null,
    credit: String? = null,
    /**
     * The screen's clock: noon on 2026-11-03 by default (D43, RECORD -2020), so no class on this rig reads the hour it runs at. The
     * navigation card carries its sundown line within 150 minutes of sunset and after it (SundownLine.isShown), which changes the room;
     * runs 41728736456, 41747193319 and 41758945602 failed classes by the hour. Evening and after-sunset classes pass their own.
     */
    private val clock: com.zynergylabs.forager.app.domain.CurrentTimeProvider = ROUTE_CARD_NOON_CLOCK,
    /** Whether each leg carries trail heights, so the card shows elevation lines; without, as the S22 showed in session 10. */
    private val legHeights: Boolean = true,
    /**
     * The zone the sundown line's times are written in. Fixed, like [clock]: the clocks are UTC instants, but the app writes them in the
     * machine's zone, and at font 2.0 the hour's digits decide whether the line fits ("12:50 AM" wraps, "4:50 PM" does not), so five
     * classes passed on CI (UTC) and failed on a Pacific machine.
     */
    private val sundownZone: java.time.ZoneId = ROUTE_CARD_TWO_DIGIT_HOUR_ZONE,
) {
    private val stops = listOf(
        CREEK,
        RIDGE,
        Waypoint("wp-falls", 45.3936, -121.7159, null, "Falls", "", 3_000L),
        Waypoint("wp-pond", 45.4036, -121.7259, null, "Pond", "", 4_000L),
        Waypoint("wp-bluff", 45.4136, -121.7359, null, "Bluff", "", 5_000L),
        Waypoint("wp-spring", 45.4236, -121.7459, null, "Spring", "", 6_000L),
    ).mapIndexed { i, stop -> names?.getOrNull(i)?.let { stop.copy(name = it) } ?: stop }

    val map = RouteMapSlot(emptyList(), credit)

    /** While set, a leg being routed waits for it, so a test can read the card with a leg in flight on the phone's terms. */
    private var heldLeg: CompletableDeferred<Unit>? = null

    /** A trail leg with heights, so each row carries its elevation line and the card is as tall as on the phone. */
    private fun trail(from: LatLng, to: LatLng): RouteLeg.Trail {
        val heights = listOf(100.0, 110.0, 104.0)
        val points = (1..heights.size).map { k -> LatLng(from.lat + (to.lat - from.lat) * k / 4, from.lng + (to.lng - from.lng) * k / 4) }
        return if (legHeights) {
            RouteLeg.Trail(listOf(from) + points + listOf(to), GeoDistance.metersBetween(from, to), trailFrom = 1, trailTo = heights.size, trailHeightsMetres = heights)
        } else {
            RouteLeg.Trail(listOf(from) + points + listOf(to), GeoDistance.metersBetween(from, to), trailFrom = 1, trailTo = heights.size)
        }
    }

    val plotting = RoutePlottingViewModel(
        routeLeg = { a, b ->
            heldLeg?.await()
            yield()
            trail(a, b)
        },
        saveRoute = { _, _, _ -> Result.failure(IllegalStateException("not saved in this test")) },
        onSaved = {},
        errorLog = { _, _, _ -> },
    )

    private var stopTouches = 0
    private var returnTouches = 0
    private var plotted = 0

    private val t = 1_700_000_000_000L
    // The rig's place: a two-place point near MadeUpPlace, so its sundown clocks (ROUTE_CARD_*_CLOCK) are pinned to the sunset at [fix].
    private val fix = LocationFix.Update(lat = 45.37, lng = -121.69, altitude = 50.0, accuracyMeters = 8f, timestampEpochMillis = t, provider = FixProvider.GPS)
    private val origin = Waypoint(id = "origin", lat = 45.38, lng = -121.69, altitude = null, name = "Start", note = "", createdAtEpochMillis = t, trackId = "t1")

    /** [dark]: under the app's theme by day (false) or at night (true), for a test that reads colours; `null` leaves it out, as before. */
    fun setScreen(withLegend: Boolean = false, reduceMotion: Boolean = false, navigating: Boolean = false, trips: List<PlannedTrip> = emptyList(), dark: Boolean? = null) {
        val store = OneCellStore()
        val viewModel = if (withLegend) mapLayersViewModel(store = store) else mapLayersViewModel()
        composeRule.setContent {
            val state by plotting.uiState.collectAsState()
            val navigatingShown = navigating || navigatingNow.value
            val screen: @androidx.compose.runtime.Composable () -> Unit = {
                MapLayersTestScreen(
                    viewModel = viewModel,
                    mapSlot = map.slot,
                    store = store,
                    waypoints = stops,
                    routePlotting = RoutePlottingControls(state, plotting),
                    uiStateTransform = { (if (navigatingShown) it.copy(liveFix = fix) else it).copy(plannedTrips = trips) },
                    navigation = if (navigatingShown) {
                        AvailabilityScreenNavigation(isReturning = true, onToggleReturning = { returnTouches++ }, navigationTarget = origin)
                    } else {
                        AvailabilityScreenNavigation(onToggleReturning = { returnTouches++ })
                    },
                    recording = AvailabilityScreenRecording(isRecording = true, onToggleRecording = { stopTouches++ }),
                    currentTime = clock,
                )
            }
            CompositionLocalProvider(LocalReduceMotion provides reduceMotion, LocalSundownClock provides sundownClockIn(composeRule.activity, sundownZone)) {
                if (dark == null) {
                    screen()
                } else {
                    com.zynergylabs.forager.app.ui.map.ForagerThemeWithNoSignal(darkTheme = dark, noSignal = kotlinx.coroutines.flow.MutableStateFlow(false), offlineRegions = emptyList()) { screen() }
                }
            }
        }
        settle()
    }

    /**
     * D32 (RECORD -1987): window insets as the platform delivers them, which Robolectric otherwise reports as zero: [left] a display
     * cutout and [right] the navigation bar, as the S22 had in landscape (s8 b3-3p-rc.xml: the L at 124 px, the rail's items ending
     * 180 px short of its edge, at 3.75 px per dp). Which kind of inset each is on the phone is inferred, not read. [bottom]: a
     * navigation bar along the bottom, as in portrait (Amendment 6, the credit while tucked, AttributionWhileTuckedTest).
     */
    fun applyInsets(left: Dp, right: Dp, bottom: Dp = 0.dp) {
        val insets = androidx.core.view.WindowInsetsCompat.Builder()
            .setInsets(androidx.core.view.WindowInsetsCompat.Type.displayCutout(), androidx.core.graphics.Insets.of(with(composeRule.density) { left.roundToPx() }, 0, 0, 0))
            .setInsets(androidx.core.view.WindowInsetsCompat.Type.navigationBars(), androidx.core.graphics.Insets.of(0, 0, with(composeRule.density) { right.roundToPx() }, with(composeRule.density) { bottom.roundToPx() }))
            .build()
        composeRule.runOnUiThread {
            androidx.core.view.ViewCompat.dispatchApplyWindowInsets(composeRule.activity.window.decorView.findViewById(android.R.id.content), insets)
        }
        settle()
    }

    /** D28: navigation started and ended after [setScreen], for a test that watches something come back when it ends. */
    val navigatingNow = androidx.compose.runtime.mutableStateOf(false)

    fun settle() {
        composeRule.mainClock.advanceTimeBy(2_000)
        composeRule.waitForIdle()
    }

    fun bounds(tag: String): DpRect = composeRule.onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()

    fun described(description: String): DpRect = composeRule.onNodeWithContentDescription(description).getUnclippedBoundsInRoot()

    fun count(tag: String) = composeRule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().size

    fun describedCount(description: String) = composeRule.onAllNodesWithContentDescription(description).fetchSemanticsNodes().size

    fun screen(): DpRect = composeRule.onRoot().getUnclippedBoundsInRoot()

    /** A long press on the bar's handle and a drag by [by], then the release. */
    fun dragBar(by: Offset) {
        val handle = bounds(BAR_MINIMIZE_TAG)
        val from = with(composeRule.density) { Offset(((handle.left + handle.right) / 2).toPx(), ((handle.top + handle.bottom) / 2).toPx()) }
        composeRule.onRoot().performTouchInput {
            down(from)
            advanceEventTime(600)
            moveTo(from + by)
            advanceEventTime(50)
            up()
        }
        settle()
    }

    fun dp(value: Dp): Float = with(composeRule.density) { value.toPx() }

    fun dragBarDown() = dragBar(Offset(0f, dp(900.dp)))

    fun dragBarAcross(rightward: Boolean) = dragBar(Offset(dp(if (rightward) 300.dp else (-300).dp), 0f))

    /** Plots up to [n] stops. The stops are the claim's setting, not its subject; the taps that plot are `RoutePlottingScreenTest`'s. */
    fun plotTo(n: Int) {
        composeRule.runOnUiThread {
            while (plotted < n) {
                if (plotted == 0) plotting.onStartPlotting(stops[0].stop()) else plotting.onWaypointTapped(stops[plotted].stop())
                plotted++
            }
        }
        settle()
    }

    /** Plots the next stop and leaves the clock alone, for a test holding it to read a frame. */
    fun tapNext() {
        composeRule.runOnUiThread { plotting.onWaypointTapped(stops[plotted].stop()) }
        plotted++
    }

    /** The next leg stays in flight until [landLeg]. */
    fun holdLegs() {
        heldLeg = CompletableDeferred()
    }

    fun landLeg() {
        composeRule.runOnUiThread { heldLeg?.complete(Unit) }
        heldLeg = null
    }

    /** Cancels the route, as the card's Cancel does, so the card closes. The touches on Cancel are `RoutePlottingScreenTest`'s. */
    fun closeCard() {
        composeRule.runOnUiThread { plotting.onCancel() }
        plotted = 0
        settle()
    }

    /** Moves the map away from the navigation view, so "Re-center" shows. */
    fun leaveNavigationView() {
        val view = map.renderMode?.navigationView ?: throw AssertionError("navigating, so the map was asked for its navigation view")
        composeRule.runOnUiThread { view.onLeftView() }
        settle()
    }

    /** A saved route of the first [n] stops, named [name]. [setScreen] must carry it, or the card closes as for a deleted trip. */
    fun savedTrip(name: String, n: Int): PlannedTrip {
        val shown = stops.take(n).map { it.stop() }
        val legs = shown.zipWithNext { a, b -> trail(a.position, b.position) }
        return PlannedTrip("saved", name, shown.first().position, null, PlottedRoute(shown, legs))
    }

    /** Opens [trip]. The opening's touches are `RouteCardLayoutTest`'s. */
    fun open(trip: PlannedTrip) {
        composeRule.runOnUiThread { plotting.onOpenSavedRoute(trip, fromTripPlanner = false) }
        settle()
    }

    fun touchHandle() {
        composeRule.onNodeWithTag(ROUTE_CARD_HANDLE_TAG).performTouchInput { click(Offset(width * 0.5f, height * 0.5f)) }
        settle()
    }

    fun setExpanded(expanded: Boolean) {
        if (plotting.uiState.value.expanded != expanded) touchHandle()
        assertEquals("precondition: the card's state", expanded, plotting.uiState.value.expanded)
    }

    fun touchesReachStopAndReturn(where: String, samples: List<Pair<Float, Float>>) {
        listOf(BAR_RECORD, BAR_RETURN).forEach { tag ->
            samples.forEach { (fx, fy) ->
                val stops = stopTouches
                val returns = returnTouches
                composeRule.onNodeWithTag(tag).performTouchInput { click(Offset(width * fx, height * fy)) }
                settle()
                assertEquals("$where: a touch at ($fx, $fy) on $tag, stop", if (tag == BAR_RECORD) stops + 1 else stops, stopTouches)
                assertEquals("$where: a touch at ($fx, $fy) on $tag, return", if (tag == BAR_RETURN) returns + 1 else returns, returnTouches)
            }
        }
    }

    fun touchesReachLayersAndAdd(where: String, samples: List<Pair<Float, Float>>) {
        samples.forEach { (fx, fy) ->
            composeRule.onNodeWithContentDescription(LAYERS_ROW_DESCRIPTION).performTouchInput { click(Offset(width * fx, height * fy)) }
            settle()
            assertEquals("$where: a touch at ($fx, $fy) on Layers opens its panel", 1, count(MAP_TYPE_PANEL_TAG))
            composeRule.onNodeWithTag(MAP_TYPE_PANEL_SCRIM_TAG).performTouchInput { click(Offset(width * 0.5f, 4f)) }
            settle()
            assertEquals("$where: the panel closed", 0, count(MAP_TYPE_PANEL_TAG))
            composeRule.onNodeWithContentDescription(BAR_ADD).performTouchInput { click(Offset(width * fx, height * fy)) }
            settle()
            assertEquals("$where: a touch at ($fx, $fy) on + opens its menu", 1, count(ADD_ACTION_TILE_TAG))
            composeRule.onNodeWithTag(ADD_ACTION_TILE_SCRIM_TAG).performTouchInput { click(Offset(width * 0.5f, 4f)) }
            settle()
            assertEquals("$where: the menu closed", 0, count(ADD_ACTION_TILE_TAG))
        }
    }

    /** With a route to save, each touch opens the save dialog; with one stop Save is off, and the touch opens nothing. */
    fun touchesAcrossSave(where: String, samples: List<Pair<Float, Float>>) {
        val canSave = plotted >= 2
        samples.forEach { (fx, fy) ->
            composeRule.onNodeWithTag(ROUTE_CARD_SAVE_TAG).performTouchInput { click(Offset(width * fx, height * fy)) }
            settle()
            assertEquals("$where: a touch at ($fx, $fy) on Save", canSave, plotting.uiState.value.saveDialogOpen)
            if (canSave) {
                composeRule.runOnUiThread { plotting.onDismissSaveDialog() }
                settle()
            }
        }
        assertFalse("$where: the save dialog is closed", plotting.uiState.value.saveDialogOpen)
    }

    /** The card's bounds meet neither the bar's nor the pill's, and the bar's are the same as [barBefore]. */
    fun assertBarUntouched(where: String, barBefore: DpRect) {
        assertEquals("$where: the bar shows, once", 1, count(MAP_ICON_CLUSTER_TAG))
        val bar = bounds(MAP_ICON_CLUSTER_TAG)
        assertSame("$where: the bar", barBefore, bar)
        val card = bounds(ROUTE_CARD_TAG)
        val pill = bounds(BAR_PILL)
        println("A14 $where: card ${card.left.value}..${card.right.value} x ${card.top.value}..${card.bottom.value}, bar ${bar.left.value}..${bar.right.value} x ${bar.top.value}..${bar.bottom.value}, pill ${pill.left.value}..${pill.right.value} x ${pill.top.value}..${pill.bottom.value}")
        assertApart("$where: the card and the bar", card, bar)
        assertApart("$where: the card and the pill", card, pill)
    }

    fun assertSame(what: String, expected: DpRect, actual: DpRect) {
        listOf(expected.left to actual.left, expected.top to actual.top, expected.right to actual.right, expected.bottom to actual.bottom).forEach { (e, a) ->
            assertEquals("$what: expected $expected, was $actual", e.value, a.value, 0.5f)
        }
    }

    fun assertApart(what: String, a: DpRect, b: DpRect) {
        val apart = a.right <= b.left + 0.5.dp || b.right <= a.left + 0.5.dp || a.bottom <= b.top + 0.5.dp || b.bottom <= a.top + 0.5.dp
        assertTrue("$what meet: $a and $b", apart)
    }

    /**
     * The text at [tag] is [expected], literally, and every character of it is laid out: no line is ellipsized, and the last line ends
     * at the text's end. Returns its line count. For a class under native graphics (Amendment 16: "nothing is cut with an ellipsis").
     */
    fun assertWhole(where: String, tag: String, expected: String): Int {
        val results = mutableListOf<TextLayoutResult>()
        composeRule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        val layout = results.single()
        assertEquals("$where: the text", expected, layout.layoutInput.text.text)
        (0 until layout.lineCount).forEach { assertFalse("$where: line $it of \"$expected\" is cut", layout.isLineEllipsized(it)) }
        assertFalse("$where: \"$expected\" overflows its box", layout.hasVisualOverflow)
        assertEquals("$where: the last line ends at the text's end", expected.length, layout.getLineEnd(layout.lineCount - 1))
        println("A16 $where: \"$expected\" lines ${layout.lineCount}, box ${composeRule.density.run { layout.size.width.toDp() }}")
        return layout.lineCount
    }

    /** The lines the text at [tag] is laid out on, for a class under native graphics. */
    fun lineCount(tag: String): Int {
        val results = mutableListOf<TextLayoutResult>()
        composeRule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        return results.single().lineCount
    }

    /** The widest ink of the text at [tag], for a class under native graphics. */
    fun ink(tag: String): Dp {
        val results = mutableListOf<TextLayoutResult>()
        composeRule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        val layout = results.single()
        return with(composeRule.density) { (0 until layout.lineCount).maxOf { layout.getLineRight(it) - layout.getLineLeft(it) }.toDp() }
    }

    /** Whether the text at [tag] is cut with an ellipsis, with its lines and the width it took, for a class under native graphics. */
    fun line(tag: String): Pair<Boolean, String>? {
        if (count(tag) == 0) return null
        val results = mutableListOf<TextLayoutResult>()
        composeRule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        val layout = results.single()
        val cut = (0 until layout.lineCount).any { layout.isLineEllipsized(it) }
        return cut to "${layout.layoutInput.text}: lines ${layout.lineCount}, cut $cut, box ${composeRule.density.run { layout.size.width.toDp() }}, ink ${composeRule.density.run { (0 until layout.lineCount).maxOf { layout.getLineRight(it) - layout.getLineLeft(it) }.toDp() }}"
    }
}
