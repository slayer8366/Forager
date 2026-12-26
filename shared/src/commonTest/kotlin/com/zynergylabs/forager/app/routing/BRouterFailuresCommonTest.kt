package com.zynergylabs.forager.app.routing

import com.zynergylabs.forager.app.domain.routing.RouteEnd
import com.zynergylabs.forager.app.domain.routing.TrailRouteFailure
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The common copy of `:app`'s `BRouterFailuresTest` (dispatch 2026-12-26-01, move 1): every BRouter v1.7.10 message
 * [BRouterFailures] names, so the iPhone's port of the engine is read the same way.
 */
class BRouterFailuresCommonTest {

    @Test
    fun eachMessageIsNamedAsItsKind() {
        val cases = mapOf(
            "from-position not mapped in existing datafile" to TrailRouteFailure.EndOutsideData(RouteEnd.START),
            "to-position not mapped in existing datafile" to TrailRouteFailure.EndOutsideData(RouteEnd.END),
            "target island detected for section 0" to TrailRouteFailure.NoPath("target island detected for section 0"),
            "start island detected for section 0" to TrailRouteFailure.NoPath("start island detected for section 0"),
            "no track found" to TrailRouteFailure.NoPath("no track found"),
            "no track found at pass=1" to TrailRouteFailure.NoPath("no track found at pass=1"),
            "datafile E0_N0.rd5 not found" to TrailRouteFailure.DataMissing("datafile E0_N0.rd5 not found"),
            "segment directory /x does not exist" to TrailRouteFailure.DataMissing("segment directory /x does not exist"),
            "file of size 100000 too short, should be 152664" to
                TrailRouteFailure.DataCorrupt("file of size 100000 too short, should be 152664"),
            "top index checksum error" to TrailRouteFailure.DataCorrupt("top index checksum error"),
            "lookup version mismatch (old rd5?) lookups.dat=10 W5_N0.rd5=9" to
                TrailRouteFailure.DataCorrupt("lookup version mismatch (old rd5?) lookups.dat=10 W5_N0.rd5=9"),
            "sub index checksum error" to TrailRouteFailure.DataCorrupt("sub index checksum error"),
            "checkum error" to TrailRouteFailure.DataCorrupt("checkum error"),
            "old, unsupported data-format" to TrailRouteFailure.DataCorrupt("old, unsupported data-format"),
            "error reading datafile W5_N0.rd5: java.lang.Exception" to
                TrailRouteFailure.DataCorrupt("error reading datafile W5_N0.rd5: java.lang.Exception"),
            "routing timeout after 30 seconds" to TrailRouteFailure.EngineFailed("routing timeout after 30 seconds"),
            "memory limit reached" to TrailRouteFailure.EngineFailed("memory limit reached"),
            "something new" to TrailRouteFailure.EngineFailed("something new"),
        )
        for ((message, expected) in cases) assertEquals<TrailRouteFailure>(expected, BRouterFailures.classify(message), message)
    }
}
