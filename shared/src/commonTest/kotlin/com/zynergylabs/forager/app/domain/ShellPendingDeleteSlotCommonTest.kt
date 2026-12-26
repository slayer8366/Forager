package com.zynergylabs.forager.app.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

/**
 * The pending-delete rule on both phones (piece F), the common copy of `:app`'s `PendingDeleteSlotTest`: pend, undo,
 * commit on timeout, commit on replacement, commit on clear, hidden while pending.
 */
class ShellPendingDeleteSlotCommonTest {

    private data class Rec(val id: String, val name: String)

    private val a = Rec("a", "Creek pin")
    private val b = Rec("b", "Big oak")
    private val c = Rec("c", "Trailhead")

    private fun slot() = PendingDeleteSlot<String, Rec> { it.id }

    @Test
    fun pendHoldsTheRecordWithItsReferenceCountAndDisplacesNothing() {
        val slot = slot()
        val displaced = slot.pend(a, entryReferenceCount = 2)

        assertNull(displaced)
        assertEquals(a, slot.pending?.item)
        assertEquals(2, slot.pending?.entryReferenceCount)
    }

    @Test
    fun undoReturnsThePendingRecordAndEmptiesTheSlotSoNothingIsLeftToCommit() {
        val slot = slot()
        slot.pend(a, entryReferenceCount = null)

        assertEquals(a, slot.undo("a"))
        assertNull(slot.pending)
        assertNull(slot.commit("a"), "after an undo there is nothing to commit")
    }

    @Test
    fun commitReturnsTheRecordOnceAndASecondCommitReturnsNothing() {
        val slot = slot()
        slot.pend(a, entryReferenceCount = 0)

        assertEquals(a, slot.commit("a"))
        assertNull(slot.pending)
        assertNull(slot.commit("a"))
    }

    @Test
    fun pendingASecondRecordDisplacesTheFirstAndHandsItBackToBeCommitted() {
        val slot = slot()
        slot.pend(a, entryReferenceCount = 0)

        val displaced = slot.pend(b, entryReferenceCount = 1)

        assertEquals(a, displaced)
        assertEquals(b, slot.pending?.item)
        assertNull(slot.undo("a"), "the displaced record is no longer undoable here")
        assertEquals(b, slot.pending?.item)
    }

    @Test
    fun pendingTheSameRecordTwiceIsOnePendingDeleteNotACommitOfItself() {
        val slot = slot()
        slot.pend(a, entryReferenceCount = 0)

        assertNull(slot.pend(a.copy(name = "Creek pin, renamed"), entryReferenceCount = 3))
        assertEquals(3, slot.pending?.entryReferenceCount)
    }

    @Test
    fun pendingTheSameRecordAgainAfterAnUndoGetsANewToken() {
        val slot = slot()
        slot.pend(a, entryReferenceCount = 0)
        val first = slot.pending!!.token
        slot.undo("a")

        slot.pend(a, entryReferenceCount = 0)

        assertNotEquals(first, slot.pending!!.token)
    }

    @Test
    fun undoOrCommitOfARecordThatIsNotThePendingOneChangesNothing() {
        val slot = slot()
        slot.pend(b, entryReferenceCount = 0)

        assertNull(slot.undo("a"))
        assertNull(slot.commit("c"))
        assertEquals(b, slot.pending?.item)
    }

    @Test
    fun takeAnyReturnsThePendingRecordAndEmptiesTheSlot() {
        val slot = slot()
        slot.pend(c, entryReferenceCount = null)

        assertEquals(c, slot.takeAny())
        assertNull(slot.pending)
        assertNull(slot.takeAny())
    }

    @Test
    fun withoutPendingHidesExactlyThePendingRecordAndNothingWhenNoneIsPending() {
        val list = listOf(a, b, c)
        val slot = slot()
        assertSame(list, list.withoutPending(slot.pending) { it.id })

        slot.pend(b, entryReferenceCount = 0)

        assertEquals(listOf(a, c), list.withoutPending(slot.pending) { it.id })
    }
}
