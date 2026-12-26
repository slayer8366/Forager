package com.zynergylabs.forager.app.domain.nextturn

import com.zynergylabs.forager.app.junitstyle.*

import kotlin.test.Test

/**
 * The turn rule on measured directions (dispatch 2026-11-06-01, Amendment 1): B1, R(30°, 30°); B3, forks; C1, the bands;
 * C2, the fork's side. Bearings are given straight, so each case's angles are exact. The route comes in heading north
 * (0°) in every case.
 */
class TurnRuleCommonTest {

    private fun judge(out: Double, vararg others: Double) = judgeJunction(inBearing = 0.0, outBearing = out, others = others.map { OtherWay(it) })

    private fun judgeWays(out: Double, vararg others: OtherWay) = judgeJunction(inBearing = 0.0, outBearing = out, others = others.toList())

    // B1: "It is a turn when another way there is straighter than the route's way, or when the route bends at least 30°
    // and is the straightest by less than 30°."

    @Test
    fun b1TurningLeftAtACrossroadsWhereTheWayStraightOnIsStraighterIsATurn() {
        val j = judge(270.0, 0.0, 90.0)
        assertEquals(JunctionClass.TURN, j.junctionClass)
        assertEquals(TurnSide.LEFT, j.side)
        assertEquals(-90.0, j.routeTurnDegrees!!, 1e-9)
        assertEquals("the way straight on is 90 degrees straighter", -90.0, j.marginDegrees!!, 1e-9)
    }

    @Test
    fun b1ASlightBendAtAJunctionWhereAnotherWayIsStraighterIsATurnHoweverSmall() {
        // The route bends 20 degrees left; another way leaves 5 degrees right: under S, but another way is straighter.
        val j = judge(340.0, 5.0, 120.0)
        assertEquals(JunctionClass.TURN, j.junctionClass)
        assertEquals(TurnSide.LEFT, j.side)
        assertEquals(-15.0, j.marginDegrees!!, 1e-9)
    }

    @Test
    fun b1AtATApproachedOnItsStemTheRouteIsTheStraightestByNothingAndItIsATurn() {
        val j = judge(90.0, 270.0)
        assertEquals(JunctionClass.TURN, j.junctionClass)
        assertEquals(TurnSide.RIGHT, j.side)
        assertEquals(0.0, j.marginDegrees!!, 1e-9)
    }

    @Test
    fun b1AWideYTheRouteTakesByAMarginUnder30DegreesBending40IsATurn() {
        val j = judge(40.0, 300.0)
        assertEquals(JunctionClass.TURN, j.junctionClass)
        assertEquals(TurnSide.RIGHT, j.side)
        assertEquals(20.0, j.marginDegrees!!, 1e-9)
    }

    @Test
    fun b1WindingThroughAJunctionBendingUnder30DegreesAndTheStraightestIsNoTurn() {
        // The other way is 15 degrees further round than the route, inside M, so only S keeps this from being a turn.
        val j = judge(25.0, 320.0)
        assertEquals(JunctionClass.STRAIGHT_ON, j.junctionClass)
        assertEquals(null, j.side)
    }

    @Test
    fun b1Bending40DegreesAndTheStraightestBy30OrMoreIsNoTurn() {
        assertEquals(JunctionClass.STRAIGHT_ON, judge(40.0, 290.0).junctionClass) // margin 30: "by less than 30" fails
        assertEquals(JunctionClass.STRAIGHT_ON, judge(40.0, 280.0).junctionClass) // margin 40
    }

    @Test
    fun b1TheBendSThresholdIsAtLeast30Degrees() {
        // The other way is 10 degrees further round than the route, so the margin is under 30 either side of S.
        assertEquals(JunctionClass.TURN, judge(30.0, 320.0).junctionClass)
        assertEquals(JunctionClass.STRAIGHT_ON, judge(29.5, 320.5).junctionClass)
    }

    @Test
    fun b1CarryingStraightOnThroughACrossroadsIsNoTurnAndCountsAPathEitherSide() {
        val j = judge(0.0, 270.0, 90.0)
        assertEquals(JunctionClass.STRAIGHT_ON, j.junctionClass)
        assertEquals(1, j.leftPaths)
        assertEquals(1, j.rightPaths)
    }

    @Test
    fun b1TheWayTheRouteCameInOnIsNeverOneOfTheOthersSoAWayBackTheSameWayChangesNothing() {
        // A way leaving almost straight back, 170 degrees round: it is a path to the right, never straighter.
        val j = judge(0.0, 170.0)
        assertEquals(JunctionClass.STRAIGHT_ON, j.junctionClass)
        assertEquals(0, j.leftPaths)
        assertEquals(1, j.rightPaths)
    }

    // B3: "a fork is where the route keeps the straightest way while another way leaves within 45° of it. The arrow is
    // keep-left when the branch leaves to the right, and keep-right when it leaves to the left."

    @Test
    fun b3KeepingTheStraightestWayWhileAnotherLeavesWithin45DegreesOfItIsAFork() {
        assertEquals(JunctionClass.FORK, judge(5.0, 325.0).junctionClass) // 40 degrees from the route's way
        assertEquals(JunctionClass.FORK, judge(0.0, 40.0).junctionClass)
    }

    @Test
    fun b3AnotherWayLeavingMoreThan45DegreesFromTheRouteSWayMakesNoFork() {
        assertEquals(JunctionClass.STRAIGHT_ON, judge(5.0, 310.0).junctionClass) // 55 degrees from it
        assertEquals(JunctionClass.STRAIGHT_ON, judge(0.0, 50.0).junctionClass)
    }

    @Test
    fun b3ATurnStaysATurnWhenAnotherWayAlsoLeavesWithin45Degrees() {
        val j = judge(270.0, 0.0, 240.0)
        assertEquals(JunctionClass.TURN, j.junctionClass)
        assertEquals(null, j.keep)
    }

    @Test
    fun b3AForkCountsNoPathsPassedSinceItIsANextTurnItself() {
        val j = judge(0.0, 30.0, 270.0)
        assertEquals(JunctionClass.FORK, j.junctionClass)
        assertEquals(0, j.leftPaths)
        assertEquals(0, j.rightPaths)
    }

    // B5, the owner: "Walkable ways only (Recommended)": "Footpaths, trails, tracks and streets count. Driveways,
    // parking-lot lanes and motorway slips don't, so a driveway never makes it \"the second left\"."

    @Test
    fun b5CarryingStraightOnAWayThatIsNotAPathIsNotCountedOnItsSideAndIsCountedApart() {
        val j = judgeWays(0.0, OtherWay(270.0), OtherWay(90.0, countsAsPath = false), OtherWay(100.0, countsAsPath = false))
        assertEquals(JunctionClass.STRAIGHT_ON, j.junctionClass)
        assertEquals(1, j.leftPaths)
        assertEquals(0, j.rightPaths)
        assertEquals(0, j.leftNotPaths)
        assertEquals(2, j.rightNotPaths)
    }

    @Test
    fun b5TheTurnRuleStillCountsEveryWaySoADrivewayStraightOnMakesTurningLeftATurn() {
        val j = judgeWays(270.0, OtherWay(0.0, countsAsPath = false))
        assertEquals(JunctionClass.TURN, j.junctionClass)
        assertEquals(TurnSide.LEFT, j.side)
    }

    // C2: the fork's side.

    @Test
    fun c2ABranchLeavingToTheRightIsKeepLeftAndToTheLeftKeepRight() {
        assertEquals(TurnSide.LEFT, judge(0.0, 30.0).keep)
        assertEquals(TurnSide.RIGHT, judge(0.0, 330.0).keep)
    }

    @Test
    fun c2WithBranchesWithin45DegreesOnBothSidesTheNearerOneSaysWhichSideToKeepTo() {
        assertEquals(TurnSide.RIGHT, judge(0.0, 340.0, 35.0).keep)
        assertEquals(TurnSide.LEFT, judge(0.0, 325.0, 15.0).keep)
    }

    // C1: "slight below 45°, plain from 45° to 134°, sharp from 135°, with left and right. There is no U-turn arrow."

    @Test
    fun c1TheBandsAreSlightBelow45PlainFrom45ToBelow135SharpFrom135() {
        assertEquals(TurnBand.SLIGHT, bandOf(44.9))
        assertEquals(TurnBand.PLAIN, bandOf(45.0))
        assertEquals(TurnBand.PLAIN, bandOf(134.9))
        assertEquals(TurnBand.SHARP, bandOf(135.0))
        assertEquals("no U-turn band", TurnBand.SHARP, bandOf(180.0))
        assertEquals("left as right", TurnBand.SLIGHT, bandOf(-44.9))
        assertEquals(TurnBand.SHARP, bandOf(-135.0))
    }

    @Test
    fun c1ATurnCarriesItsBandFromTheRouteSOwnTurn() {
        assertEquals(TurnBand.SLIGHT, judge(340.0, 5.0).band)
        assertEquals(TurnBand.PLAIN, judge(270.0, 0.0).band)
        assertEquals(TurnBand.SHARP, judge(210.0, 0.0, 90.0).band)
        assertEquals(TurnSide.LEFT, judge(210.0, 0.0, 90.0).side)
    }
}
