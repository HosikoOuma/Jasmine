package com.nkds.hosikoouma.jasmine.core.utils

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import kotlin.random.Random

class PlaybackOrderTest {
    @Test
    fun emptyAndSingleItemQueues() {
        assertArrayEquals(intArrayOf(), PlaybackOrder.shuffled(0, -1))
        assertArrayEquals(intArrayOf(0), PlaybackOrder.shuffled(1, -1))
        assertArrayEquals(intArrayOf(0), PlaybackOrder.shuffled(1, 100))
    }

    @Test
    fun currentTrackIsFirstAndEveryTrackOccursOnce() {
        for (anchor in listOf(0, 1, 42, 999)) {
            val order = PlaybackOrder.shuffled(1_000, anchor, random = Random(7))
            assertEquals(anchor, order.first())
            assertArrayEquals(IntArray(1_000) { it }, order.sortedArray())
            assertFalse(order.contentEquals(IntArray(1_000) { it }))
        }
    }

    @Test
    fun manualTracksFollowCurrentTrackInTheirExistingOrder() {
        val order = PlaybackOrder.shuffled(
            10, 4, setOf(-1, 1, 4, 5, 6, 8, 20), Random(12)
        )
        assertArrayEquals(intArrayOf(4, 5, 6, 8), order.take(4).toIntArray())
        assertArrayEquals(IntArray(10) { it }, order.sortedArray())
    }

    @Test
    fun allUpcomingTracksCanBeManual() {
        assertArrayEquals(
            intArrayOf(0, 1, 2, 3),
            PlaybackOrder.shuffled(4, 0, setOf(1, 2, 3), Random(0))
        )
    }

    @Test
    fun insertNextAtEndOfTimelinePreservesExistingShuffleOrder() {
        assertArrayEquals(
            intArrayOf(2, 4, 5, 0, 3, 1),
            PlaybackOrder.insertAfter(intArrayOf(2, 0, 3, 1), 4, 2, 2)
        )
    }

    @Test
    fun insertInMiddleRemapsOriginalIndicesWithoutReshuffling() {
        assertArrayEquals(
            intArrayOf(4, 2, 3, 0, 5, 1),
            PlaybackOrder.insertAfter(intArrayOf(2, 0, 3, 1), 2, 2, 2)
        )
    }

    @Test
    fun newManualItemsFollowTheExistingManualBlock() {
        val original = intArrayOf(2, 4, 5, 0, 3, 1)
        assertArrayEquals(
            intArrayOf(2, 4, 5, 6, 7, 0, 3, 1),
            PlaybackOrder.insertAfter(original, 6, 2, 5)
        )
        assertArrayEquals(intArrayOf(2, 4, 5, 0, 3, 1), original)
    }

    @Test
    fun insertIntoEmptyQueueAndInsertNothing() {
        assertArrayEquals(intArrayOf(0, 1), PlaybackOrder.insertAfter(intArrayOf(), 0, 2, -1))
        assertArrayEquals(intArrayOf(2, 0, 1), PlaybackOrder.insertAfter(intArrayOf(2, 0, 1), 1, 0, 2))
    }

    @Test
    fun movingUsesMediaIndicesRatherThanQueuePositions() {
        val original = intArrayOf(4, 1, 3, 0, 2)
        assertArrayEquals(intArrayOf(4, 3, 0, 1, 2), PlaybackOrder.move(original, 1, 0))
        assertArrayEquals(intArrayOf(4, 0, 1, 3, 2), PlaybackOrder.move(original, 0, 1))
        assertArrayEquals(intArrayOf(4, 1, 3, 0, 2), original)
    }

    @Test
    fun moveToSamePositionAndMoveToBothEnds() {
        val order = intArrayOf(3, 2, 1, 0)
        assertArrayEquals(order, PlaybackOrder.move(order, 2, 2))
        assertArrayEquals(intArrayOf(0, 3, 2, 1), PlaybackOrder.move(order, 0, 3))
        assertArrayEquals(intArrayOf(2, 1, 0, 3), PlaybackOrder.move(order, 3, 0))
    }

    @Test
    fun largeQueueSurvivesShuffleInsertionAndMoveWithoutLosingTracks() {
        val size = 100_000
        val order = PlaybackOrder.shuffled(size, 50_000, setOf(50_001, 50_002), Random(42))
        val inserted = PlaybackOrder.insertAfter(order, size, 100, 50_002)
        val moved = PlaybackOrder.move(inserted, size + 99, 50_001)
        assertEquals(50_000, moved.first())
        assertEquals(size + 99, moved[1])
        assertArrayEquals(IntArray(size + 100) { it }, moved.sortedArray())
    }

    @Test(expected = IllegalArgumentException::class)
    fun cannotMoveMissingItem() {
        PlaybackOrder.move(intArrayOf(0, 1), 5, 1)
    }
}
