package com.nkds.hosikoouma.jasmine.core.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class MovedListViewTest {
    @Test
    fun everyMoveMatchesMovingAnItemInACopy() {
        for (size in 1..12) {
            val source = List(size) { it }
            for (from in source.indices) {
                for (to in source.indices) {
                    val expected = source.toMutableList().apply { add(to, removeAt(from)) }
                    assertEquals("size=$size, from=$from, to=$to", expected, MovedListView(source, from, to))
                    assertEquals(List(size) { it }, source)
                }
            }
        }
    }

    @Test
    fun millionItemQueueIsNotScannedOrCopiedWhenReordered() {
        val source = CountingList(1_000_000)
        val view = MovedListView(source, 900_000, 5)
        assertEquals(0, source.reads)
        assertEquals(1_000_000, view.size)
        assertEquals(900_000, view[5])
        assertEquals(5, view[6])
        assertEquals(899_999, view[900_000])
        assertEquals(999_999, view.last())
        assertEquals(4, source.reads)
    }

    @Test
    fun advancingThroughALargeQueueDoesNotCopyTheRemainingTracks() {
        val source = CountingList(100_000)
        repeat(1_000) { currentIndex ->
            val upNext = source.subList(currentIndex + 1, source.size)
            assertEquals(source.size - currentIndex - 1, upNext.size)
        }
        assertEquals(0, source.reads)
    }

    @Test
    fun reversingADragUsesTheOriginalOrder() {
        val original = listOf("a", "b", "c", "d", "e")
        assertEquals(listOf("a", "c", "d", "b", "e"), MovedListView(original, 1, 3))
        assertEquals(listOf("a", "c", "b", "d", "e"), MovedListView(original, 1, 2))
        assertEquals(original, MovedListView(original, 1, 1))
    }

    @Test
    fun aSecondDragCanStartBeforeThePlayerAcknowledgesTheFirstOne() {
        val first = MovedListView(listOf("a", "b", "c", "d"), 0, 2)
        assertEquals(listOf("b", "c", "a", "d"), first)
        assertEquals(listOf("d", "b", "c", "a"), MovedListView(first, 3, 0))
    }

    @Test
    fun duplicateValuesRetainTheirOwnObjectIdentities() {
        val first = String(charArrayOf('a'))
        val second = String(charArrayOf('a'))
        val view = MovedListView(listOf(first, second), 0, 1)
        assertSame(second, view[0])
        assertSame(first, view[1])
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsAnInvalidMove() {
        MovedListView(listOf(1), 0, 1)
    }

    @Test(expected = IndexOutOfBoundsException::class)
    fun rejectsAnInvalidRead() {
        MovedListView(listOf(1), 0, 0)[-1]
    }

    private class CountingList(override val size: Int) : AbstractList<Int>() {
        var reads = 0
        override fun get(index: Int): Int {
            reads++
            return index
        }
    }
}
