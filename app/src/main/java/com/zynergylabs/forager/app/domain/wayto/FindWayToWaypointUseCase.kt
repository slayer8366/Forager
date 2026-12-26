package com.zynergylabs.forager.app.domain.wayto

import com.zynergylabs.forager.app.domain.ErrorLog
import com.zynergylabs.forager.app.domain.GeoDistance
import com.zynergylabs.forager.app.domain.OfflineMapRepository
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.routedata.RegionRouteData
import com.zynergylabs.forager.app.domain.routedata.RouteDataForPoint
import com.zynergylabs.forager.app.domain.routedata.RouteDataForPoints
import com.zynergylabs.forager.app.domain.routedata.contains
import com.zynergylabs.forager.app.domain.routedata.needsAppUpdate
import com.zynergylabs.forager.app.domain.routedata.routeDataForPoints
import com.zynergylabs.forager.app.domain.routing.RouteEnd
import com.zynergylabs.forager.app.domain.routing.TrailEngineSource
import com.zynergylabs.forager.app.domain.routing.TrailRouteFailure
import com.zynergylabs.forager.app.domain.routing.TrailRouteResult
import com.zynergylabs.forager.app.domain.wayhome.WayHome
import com.zynergylabs.forager.app.domain.wayhome.WayHomePart
import com.zynergylabs.forager.app.domain.wayhome.WayHomePartKind
import java.io.File

/**
 * The way from the walker to a waypoint along trails, or why it is today's straight line (dispatch 2026-10-26-10, step 6
 * PR 2; the rulings are RECORD -1652 and -1653). Pure domain: it reads the downloaded regions and routes through the
 * engine [engines] gives, behind the interfaces Forager owns; no Android, and no fix of its own (the caller passes the
 * walker's position). Called by the waypoint navigation since step 6 PR 3 (`ui/availability/AvailabilityWaypointRoute`),
 * at the first fix after Navigate and on a re-route, in the foreground only (Q5).
 *
 * ## The steps
 *
 * 1. **The region:** the newest download with routes holding both ends ([routeDataForPoints]). When no download holds
 *    both, the waypoint is in another area, whatever either end's routes are (RECORD -1666).
 * 2. **One trail route** from the walker to the waypoint. The engine matches each end to its nearest routable way within
 *    its reach (250 m for BRouter v1.7.10 with dynamic range off) and starts and ends the route there, on the trail
 *    (`domain/routing/TrailRouter`'s [com.zynergylabs.forager.app.domain.routing.TrailRoute]: "the gap from the walker to
 *    the trail is not part of it"). So the route's first point is the trail point nearest the walker and its last the
 *    trail point nearest the waypoint, and no separate snap is asked for: one engine run, not three
 *    (`BRouterTrailSnapperTest` pins that a snap is where a route from the point starts). An end with no way within
 *    reach fails for that end, which names the note (Q2).
 * 3. **The area check:** every point of the trail route inside the rectangle the region's routes were cut to.
 * 4. **The ends** ([ends], way-to dispatch 2026-10-28): a pin at a building is reached from the street in front of it,
 *    never the nearest way just for being nearest, nor up a private way; a pin off a trail keeps the engine's end. Both
 *    straight legs must cross no building, fence or river, or the result is the straight line with the note saying so.
 * 5. **The line:** a straight lead-in to the route's first point (Q1 (a)), the route, and a straight final leg from its
 *    last point to the waypoint (Q2), in [WayHome]'s three slots ([WayToWaypointResult.AlongTrails]).
 *
 * **Always worth it** (Q3 as superseded at RECORD -1653, the owner: "It's always worth it"): there is no short-walk
 * cut-off and no detour limit. A waypoint 100 m away near a trail gets the trail route like any other.
 *
 * ## The fallbacks, and the log
 *
 * Every way it falls back to the straight line names its [WayToWaypointNote] and is logged once per call, through
 * [errorLog] (CLAUDE.md: no default fallback that isn't logged when it fires), in words, never a position. An end that
 * goes by trail as today because the map there cannot vouch for it ([WayToEnds.Settled.Route.byTrail]) is logged the
 * same way, once per end per call.
 *
 * **What each end became** (dispatch 2026-11-05-07; the owner: "Add one log line first (Recommended)"). Every search that
 * reaches the ends step logs one line at info level through [info], under the same tag, before any of the lines above:
 * what the walker's end and the waypoint's end were planned as, and why ([WayToEndsRecord]). It names lengths, ranks
 * and reasons, never a position. A search that falls back before the ends step has no such line, since no end was
 * judged; its straight line says why.
 */
class FindWayToWaypointUseCase(
    private val offlineMapRepository: OfflineMapRepository,
    private val engines: TrailEngineSource,
    private val errorLog: ErrorLog,
    /**
     * Settles the route's ends (way-to dispatch 2026-10-28, PR 5): the street drop-off for a pin at a building, and the
     * gates on both straight legs (`StreetDropOffEnds` in production). A refusal is today's straight line with its note.
     */
    private val ends: WayToEnds,
    /**
     * Where the info-level line goes (dispatch 2026-11-05-07): `Log.i` in production (`AppContainer`), and nothing by
     * default, so the tests of other steps need not say. [ErrorLog] has only a warning level.
     */
    private val info: (tag: String, message: String) -> Unit = { _, _ -> },
    /**
     * Told of every trail route this finds, with the route data it was found on (dispatch 2026-11-06-01, Phase 2a): the
     * next turn's M1 line (`domain/nextturn/RouteTurnsLog`) in production, nothing by default. Called once per search
     * that returns [WayToWaypointResult.AlongTrails], just before it returns; never for the straight line.
     */
    private val trailRouteFound: (way: WayHome, routeData: File) -> Unit = { _, _ -> },
) {

    /** [accuracyMeters] is the accuracy [from]'s fix reports, null when it reports none (A2: the pick-up needs a good fix). */
    suspend operator fun invoke(from: LatLng, waypoint: LatLng, accuracyMeters: Float? = null): WayToWaypointResult {
        val regions = offlineMapRepository.listRegions().getOrElse { error ->
            return straight(WayToWaypointNote.ROUTES_UNREADABLE, "the downloaded regions could not be listed", error)
        }
        val routes = when (val data = routeDataForPoints(from, waypoint, regions)) {
            is RouteDataForPoints.Found -> data
            RouteDataForPoints.InDifferentAreas -> return straight(WayToWaypointNote.WAYPOINT_IN_ANOTHER_AREA, "no one downloaded area with routes holds both ends")
            RouteDataForPoints.NoRegionCovers -> return straight(WayToWaypointNote.NO_TRAIL_ROUTES, "no downloaded area covers either end")
            is RouteDataForPoints.NotUsable -> return notUsable(data)
        }
        val engine = engines.engine().getOrElse { error ->
            return straight(WayToWaypointNote.NO_ROUTE_FOUND, "the routing profile could not be installed", error)
        }
        val found = when (val result = engine.router.route(from, waypoint, routes.folder)) {
            is TrailRouteResult.Found -> result.route
            is TrailRouteResult.Failed -> return failedOn(result.failure)
        }
        // The engine hands on no route of under two points (`BRouterTrailRouter.foundRoute`); said plainly if one ever comes.
        if (found.points.size < 2) return straight(WayToWaypointNote.NO_ROUTE_FOUND, "the trail route has ${found.points.size} points")
        if (found.points.any { !routes.area.contains(it) }) {
            return straight(WayToWaypointNote.LEAVES_AREA, "the trail route runs outside region ${routes.regionId}'s area")
        }
        // Step 5 (way-to dispatch 2026-10-28): the ends. A street end at the waypoint moves to its drop-off and, on a good
        // fix, one at the walker to its pick-up (dispatch 2026-11-04-04, A2), in one re-run; both legs are gated.
        val settled = ends.settle(from, accuracyMeters, waypoint, found, File(routes.folder)) { a, b -> engine.router.route(a, b, routes.folder) }
        // Dispatch 2026-11-05-07: what each end became, once per search that gets this far, before today's lines.
        info(TAG, settled.ends?.line() ?: WayToEndsRecord.NOT_RECORDED)
        val route = when (settled) {
            is WayToEnds.Settled.Refused -> return straight(settled.note, "the route's ends: ${settled.reason}")
            is WayToEnds.Settled.Route -> settled.route.also { settled.byTrail.forEach(::byTrail) }
        }
        if (route !== found && route.points.any { !routes.area.contains(it) }) {
            return straight(WayToWaypointNote.LEAVES_AREA, "the re-run route, to the drop-off or from the pick-up, runs outside region ${routes.regionId}'s area")
        }
        val nearWalker = route.points.first()
        val nearWaypoint = route.points.last()
        val way = WayHome(
            trackBack = WayHomePart(WayHomePartKind.STRAIGHT, listOf(from, nearWalker), GeoDistance.metersBetween(from, nearWalker)),
            trail = WayHomePart(WayHomePartKind.TRAIL, route.points, route.lengthMetres.toDouble()),
            trackToStart = WayHomePart(WayHomePartKind.STRAIGHT, listOf(nearWaypoint, waypoint), GeoDistance.metersBetween(nearWaypoint, waypoint)),
            // The straight legs are their own parts here, so the trail part has no joints inside it.
            trailJointMeters = 0.0,
            regionId = routes.regionId,
        )
        trailRouteFound(way, File(routes.folder))
        return WayToWaypointResult.AlongTrails(way, routeData = File(routes.folder))
    }

    /**
     * Regions holding both ends whose routes are not usable, as the way home words the same states
     * (`FindWayHomeUseCase.routesFor`). Only a region holding both ends is said here (Amendment 1, item 2, RECORD -1666).
     */
    private fun notUsable(data: RouteDataForPoints.NotUsable): WayToWaypointResult =
        when (val state = data.state) {
            is RouteDataForPoint.SquareMissing -> straight(WayToWaypointNote.NO_TRAIL_ROUTES, "region ${state.regionId}'s routes lack square ${state.square}")
            is RouteDataForPoint.NotStored -> when (val routes = state.routeData) {
                is RegionRouteData.Damaged -> straight(WayToWaypointNote.ROUTES_UNREADABLE, "region ${state.regionId}'s routes are damaged")
                RegionRouteData.NotFetched -> straight(WayToWaypointNote.ROUTES_NOT_DOWNLOADED, "region ${state.regionId}'s routes were never fetched")
                is RegionRouteData.Missing -> if (routes.reason.needsAppUpdate()) {
                    straight(WayToWaypointNote.ROUTES_NEED_APP_UPDATE, "region ${state.regionId}'s route fetch needs an app update (${routes.reason.code})")
                } else {
                    straight(WayToWaypointNote.ROUTES_NOT_DOWNLOADED, "region ${state.regionId}'s route fetch failed (${routes.reason.code})")
                }
                RegionRouteData.Fetching -> straight(WayToWaypointNote.ROUTES_FETCHING, "region ${state.regionId}'s routes are being fetched")
                RegionRouteData.NoneHere -> straight(WayToWaypointNote.NO_TRAIL_ROUTES, "the server has no trail routes for region ${state.regionId}")
                // routeDataForPoints never reports stored routes as not stored; said plainly if it ever does.
                is RegionRouteData.Stored -> straight(WayToWaypointNote.ROUTES_UNREADABLE, "region ${state.regionId}'s stored routes were reported as not stored")
            }
            // routeDataForPoints hands on only the two states above; said plainly if it ever hands on another.
            is RouteDataForPoint.Found, RouteDataForPoint.NoRegionCovers -> straight(WayToWaypointNote.ROUTES_UNREADABLE, "the routes were reported unusable as ${state.javaClass.simpleName}")
        }

    /** A failure from the engine, as its note: which end is far from a trail, an end's square with no routes, unreadable data, or no route found. */
    private fun failedOn(failure: TrailRouteFailure): WayToWaypointResult {
        val note = when (failure) {
            // A square with no route file is a gap in the route build, not distance from a trail (RECORD -1667).
            is TrailRouteFailure.EndOutsideData -> when {
                failure.squareHasNoFile -> WayToWaypointNote.NO_TRAIL_ROUTES
                failure.end == RouteEnd.START -> WayToWaypointNote.WALKER_FAR_FROM_TRAIL
                else -> WayToWaypointNote.WAYPOINT_FAR_FROM_TRAIL
            }
            is TrailRouteFailure.DataMissing, is TrailRouteFailure.DataCorrupt -> WayToWaypointNote.ROUTES_UNREADABLE
            is TrailRouteFailure.NoPath, is TrailRouteFailure.EngineFailed -> WayToWaypointNote.NO_ROUTE_FOUND
        }
        val noFile = if (failure is TrailRouteFailure.EndOutsideData && failure.squareHasNoFile) " (the ${failure.end} end's square has no route file)" else ""
        return straight(note, "routing from the walker to the waypoint failed: ${failure.javaClass.simpleName}$noFile")
    }

    /** The straight line, with [note]; logged once, here (see the class doc, "The fallbacks, and the log"). */
    private fun straight(note: WayToWaypointNote, reason: String, cause: Throwable? = null): WayToWaypointResult {
        errorLog.w(TAG, "The way to the waypoint is the straight line (${note.name}): $reason.", WayToWaypointFallback(reason, cause))
        return WayToWaypointResult.StraightLine(note)
    }

    /**
     * An end that went by trail as today, with no drop-off and its leg ungated (dispatch 2026-11-04-04, A1 and A4): the
     * map there could not be read or carries no fence data. Not a straight line, but a fallback all the same, so logged
     * once per end per call, as the straight line's are.
     */
    private fun byTrail(end: WayToEnds.ByTrail) {
        errorLog.w(TAG, "The way to the waypoint keeps the engine's end by trail, with no drop-off and the leg not gated: ${end.reason}.", WayToWaypointFallback(end.reason, end.cause))
    }

    /** What [errorLog] is handed for a fallback: [ErrorLog] takes a throwable, and this names the reason. */
    class WayToWaypointFallback(reason: String, cause: Throwable?) : Exception(reason, cause)

    private companion object {
        const val TAG = "FindWayToWaypoint"
    }
}
