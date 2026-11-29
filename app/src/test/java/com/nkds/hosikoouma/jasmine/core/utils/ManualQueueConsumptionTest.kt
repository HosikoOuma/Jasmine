package com.nkds.hosikoouma.jasmine.core.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ManualQueueConsumptionTest {
    private fun passed(order: IntArray, from: Int, to: Int, manual: Set<Int>): List<Int> {
        val positions = order.withIndex().associate { it.value to it.index }
        return ManualQueueConsumption.passedIndices(
            size = order.size,
            fromIndex = from,
            toIndex = to,
            nextIndex = { index -> order.getOrElse(positions.getValue(index) + 1) { -1 } },
            isManual = { it in manual }
        )
    }

    @Test
    fun leavingAManualTrackConsumesOnlyThatEntry() {
        assertEquals(listOf(1), passed(intArrayOf(0, 1, 2, 3), 1, 2, setOf(1, 2)))
        assertTrue(passed(intArrayOf(0, 1, 2, 3), 0, 1, setOf(1, 2)).isEmpty())
    }

    @Test
    fun jumpingForwardConsumesSkippedManualEntriesButNotTheDestination() {
        assertEquals(listOf(1, 2), passed(intArrayOf(0, 1, 2, 3, 4), 0, 4, setOf(1, 2, 4)))
    }

    @Test
    fun shuffledTraversalUsesPlaybackOrderRatherThanOriginalIndices() {
        assertEquals(listOf(4, 5), passed(intArrayOf(2, 4, 5, 0, 3, 1), 4, 0, setOf(4, 5)))
        assertEquals(listOf(4), passed(intArrayOf(2, 4, 5, 0, 3, 1), 4, 5, setOf(4, 5)))
    }

    @Test
    fun goingBackConsumesOnlyTheEntryBeingLeft() {
        assertEquals(listOf(2), passed(intArrayOf(0, 1, 2, 3, 4), 2, 0, setOf(1, 2, 3, 4)))
        assertTrue(passed(intArrayOf(0, 1, 2, 3, 4), 2, 0, setOf(1, 3, 4)).isEmpty())
    }

    @Test
    fun repeatAllWrapConsumesTheLastManualEntry() {
        assertEquals(listOf(3), passed(intArrayOf(0, 1, 2, 3), 3, 0, setOf(1, 3)))
    }

    @Test
    fun repeatingOrSeekingWithinTheSameTrackKeepsIt() {
        assertTrue(passed(intArrayOf(0, 1, 2), 1, 1, setOf(1)).isEmpty())
    }

    @Test
    fun missingPositionsDoNotConsumeEntries() {
        assertTrue(passed(intArrayOf(), -1, -1, emptySet()).isEmpty())
        assertTrue(passed(intArrayOf(0, 1), -1, 1, setOf(0)).isEmpty())
        assertTrue(passed(intArrayOf(0, 1), 0, -1, setOf(0)).isEmpty())
    }

    @Test
    fun passingAnOrdinaryTrackOnlyVisitsThatTrack() {
        var visits = 0
        assertTrue(ManualQueueConsumption.passedIndices(
            size = 100_000,
            fromIndex = 50_000,
            toIndex = 50_001,
            nextIndex = { it + 1 },
            isManual = { visits++; false }
        ).isEmpty())
        assertEquals(1, visits)
    }

    @Test
    fun consumedCopiesDoNotReturnAfterShuffleIsEnabledAndDisabled() {
        // X and Y are extra copies added between A and B; the library copy of X remains.
        val queue = mutableListOf("A", "X-queue", "Y-queue", "B", "X-original", "C")
        val manual = setOf("X-queue", "Y-queue")
        val order = IntArray(queue.size) { it }
        val consumed = passed(order, 0, 3, queue.indices.filter { queue[it] in manual }.toSet())
        consumed.sortedDescending().forEach { queue.removeAt(it) }

        val shuffled = PlaybackOrder.shuffled(queue.size, queue.indexOf("B"), random = Random(7)).map { queue[it] }
        assertFalse(shuffled.any { it in manual })
        assertFalse(queue.any { it in manual })
        assertTrue(queue.contains("X-original"))
        assertEquals(listOf("A", "B", "X-original", "C"), queue)
    }

    @Test
    fun copiesAddedAtTheEndDuringShuffleDoNotReturnWhenShuffleIsDisabled() {
        val queue = mutableListOf("A", "B", "C", "D", "X-queue", "Y-queue")
        val shuffledOrder = intArrayOf(1, 4, 5, 3, 0, 2)
        val consumed = passed(shuffledOrder, 4, 3, setOf(4, 5))
        consumed.sortedDescending().forEach { queue.removeAt(it) }
        assertEquals(listOf("A", "B", "C", "D"), queue)
    }
}
